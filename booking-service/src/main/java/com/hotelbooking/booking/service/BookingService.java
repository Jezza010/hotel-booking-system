package com.hotelbooking.booking.service;

import com.hotelbooking.booking.dto.BookingDto;
import com.hotelbooking.booking.dto.ConfirmAvailabilityRequest;
import com.hotelbooking.booking.dto.CreateBookingRequest;
import com.hotelbooking.booking.dto.ReleaseRequest;
import com.hotelbooking.booking.dto.RoomDto;
import com.hotelbooking.booking.entity.Booking;
import com.hotelbooking.booking.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {
    
    private final BookingRepository bookingRepository;
    private final HotelServiceClient hotelServiceClient;
    
    private static final int MAX_RETRIES = 3;
    private static final long INITIAL_RETRY_DELAY_MS = 100;
    
    @Transactional
    public BookingDto createBooking(Long userId, CreateBookingRequest request, String jwtToken) {
        String requestId = request.getRequestId() != null ? request.getRequestId() : UUID.randomUUID().toString();
        
        bookingRepository.findByRequestId(requestId).ifPresent(existing -> {
            log.info("Booking with requestId {} already exists: {}", requestId, existing.getId());
            throw new ResponseStatusException(HttpStatus.CONFLICT, 
                    "Booking with this requestId already exists");
        });
        
        Long roomId = request.getRoomId();
        
        if (Boolean.TRUE.equals(request.getAutoSelect())) {
            List<RoomDto> recommendedRooms = hotelServiceClient.getRecommendedRooms();
            if (recommendedRooms.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No available rooms");
            }
            roomId = recommendedRooms.get(0).getId();
            log.info("Auto-selected room {} for user {}", roomId, userId);
        }
        
        if (roomId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Room ID is required");
        }
        
        Booking booking = new Booking();
        booking.setUserId(userId);
        booking.setRoomId(roomId);
        booking.setStartDate(request.getStartDate());
        booking.setEndDate(request.getEndDate());
        booking.setStatus(Booking.BookingStatus.PENDING);
        booking.setRequestId(requestId);
        booking.setCreatedAt(LocalDateTime.now());
        
        Booking savedBooking = bookingRepository.save(booking);
        log.info("Created booking {} in PENDING status with requestId {}", savedBooking.getId(), requestId);
        
        try {
            confirmAvailabilityWithRetry(savedBooking.getId(), roomId, request.getStartDate(), 
                                        request.getEndDate(), requestId, jwtToken);
            
            savedBooking.setStatus(Booking.BookingStatus.CONFIRMED);
            bookingRepository.save(savedBooking);
            log.info("Booking {} confirmed", savedBooking.getId());
            
            try {
                hotelServiceClient.finalizeBooking(roomId, savedBooking.getId(), 
                    request.getStartDate(), request.getEndDate(), jwtToken);
                log.info("Booking {} finalized in Hotel Service", savedBooking.getId());
            } catch (Exception finalizeException) {
                log.error("Error finalizing booking {} in Hotel Service, but booking is already confirmed", 
                    savedBooking.getId(), finalizeException);
            }
            
        } catch (Exception e) {
            log.error("Failed to confirm availability for booking {}, compensating", savedBooking.getId(), e);
            
            savedBooking.setStatus(Booking.BookingStatus.CANCELLED);
            bookingRepository.save(savedBooking);
            
            try {
                ReleaseRequest releaseRequest = new ReleaseRequest(requestId);
                hotelServiceClient.releaseRoom(roomId, releaseRequest);
            } catch (Exception releaseException) {
                log.error("Error releasing room {} during compensation", roomId, releaseException);
            }
            
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, 
                    "Failed to confirm room availability: " + e.getMessage());
        }
        
        return toDto(savedBooking);
    }
    
    private void confirmAvailabilityWithRetry(Long bookingId, Long roomId, LocalDate startDate, 
                                             LocalDate endDate, String requestId, String jwtToken) {
        ConfirmAvailabilityRequest confirmRequest = new ConfirmAvailabilityRequest();
        confirmRequest.setStartDate(startDate);
        confirmRequest.setEndDate(endDate);
        confirmRequest.setBookingId(bookingId);
        confirmRequest.setRequestId(requestId);
        
        long delay = INITIAL_RETRY_DELAY_MS;
        Exception lastException = null;
        
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                log.info("Attempting to confirm availability for booking {} (attempt {}/{})", 
                        bookingId, attempt, MAX_RETRIES);
                
                hotelServiceClient.confirmAvailability(roomId, confirmRequest, jwtToken);
                log.info("Successfully confirmed availability for booking {} on attempt {}", 
                        bookingId, attempt);
                return;
                
            } catch (Exception e) {
                lastException = e;
                log.warn("Attempt {} failed for booking {}: {}", attempt, bookingId, e.getMessage());
                
                if (attempt < MAX_RETRIES) {
                    try {
                        Thread.sleep(delay);
                        delay *= 2;
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Retry interrupted", ie);
                    }
                }
            }
        }
        
        log.error("All {} retry attempts failed for booking {}", MAX_RETRIES, bookingId);
        throw new RuntimeException("Failed to confirm availability after " + MAX_RETRIES + " attempts", 
                lastException);
    }
    
    @Transactional(readOnly = true)
    public List<BookingDto> getUserBookings(Long userId) {
        return bookingRepository.findByUserId(userId).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public BookingDto getBooking(Long id, Long userId) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        
        if (!booking.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        
        return toDto(booking);
    }
    
    @Transactional
    public void cancelBooking(Long id, Long userId) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        
        if (!booking.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        
        if (booking.getStatus() == Booking.BookingStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking already cancelled");
        }
        
        boolean wasConfirmed = booking.getStatus() == Booking.BookingStatus.CONFIRMED;
        
        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);
        
        if (wasConfirmed) {
            try {
                hotelServiceClient.cancelBooking(id);
            } catch (Exception e) {
                log.error("Error cancelling booking {} in Hotel Service", id, e);
            }
        } else {
            try {
                ReleaseRequest releaseRequest = new ReleaseRequest(booking.getRequestId());
                hotelServiceClient.releaseRoom(booking.getRoomId(), releaseRequest);
            } catch (Exception e) {
                log.error("Error releasing room during cancellation", e);
            }
        }
        
        log.info("Booking {} cancelled by user {}", id, userId);
    }
    
    private BookingDto toDto(Booking booking) {
        return new BookingDto(
                booking.getId(),
                booking.getUserId(),
                booking.getRoomId(),
                booking.getStartDate(),
                booking.getEndDate(),
                booking.getStatus(),
                booking.getCreatedAt(),
                booking.getRequestId()
        );
    }
}

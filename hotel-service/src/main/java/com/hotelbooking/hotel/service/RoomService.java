package com.hotelbooking.hotel.service;

import com.hotelbooking.hotel.dto.ConfirmAvailabilityRequest;
import com.hotelbooking.hotel.dto.ReleaseRequest;
import com.hotelbooking.hotel.dto.RoomDto;
import com.hotelbooking.hotel.entity.Room;
import com.hotelbooking.hotel.entity.RoomBooking;
import com.hotelbooking.hotel.repository.RoomBookingRepository;
import com.hotelbooking.hotel.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoomService {
    
    private final RoomRepository roomRepository;
    private final RoomBookingRepository roomBookingRepository;
    
    @Transactional
    public RoomDto createRoom(RoomDto roomDto) {
        Room room = new Room();
        room.setHotelId(roomDto.getHotelId());
        room.setNumber(roomDto.getNumber());
        room.setAvailable(roomDto.getAvailable() != null ? roomDto.getAvailable() : true);
        room.setTimesBooked(0);
        Room saved = roomRepository.save(room);
        return toDto(saved);
    }
    
    @Transactional(readOnly = true)
    public List<RoomDto> getAvailableRooms() {
        return roomRepository.findAvailableRooms().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public List<RoomDto> getRecommendedRooms() {
        return roomRepository.findAvailableRoomsOrderedByTimesBooked().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }
    
    @Transactional
    public void confirmAvailability(Long roomId, ConfirmAvailabilityRequest request) {
        log.info("Confirming availability for room {} with requestId {}", roomId, request.getRequestId());
        
        Room room = roomRepository.findByIdWithLock(roomId);
        if (room == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found");
        }
        
        if (!room.getAvailable()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Room is not available");
        }
        
        if (roomBookingRepository.existsOverlappingBooking(roomId, request.getStartDate(), request.getEndDate())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Room is already booked for these dates");
        }
        
        if (room.getLockRequestId() != null && room.getLockRequestId().equals(request.getRequestId())) {
            log.info("Room {} already locked with requestId {}, returning success", roomId, request.getRequestId());
            return;
        }
        
        room.setLockedUntil(request.getEndDate());
        room.setLockRequestId(request.getRequestId());
        roomRepository.save(room);
        
        log.info("Room {} locked until {} for requestId {}", roomId, request.getEndDate(), request.getRequestId());
    }
    
    @Transactional
    public void releaseRoom(Long roomId, ReleaseRequest request) {
        log.info("Releasing room {} with requestId {}", roomId, request.getRequestId());
        
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
        
        if (room.getLockRequestId() != null && room.getLockRequestId().equals(request.getRequestId())) {
            room.setLockedUntil(null);
            room.setLockRequestId(null);
            roomRepository.save(room);
            log.info("Room {} released for requestId {}", roomId, request.getRequestId());
        } else {
            log.warn("Room {} lock requestId mismatch or not locked", roomId);
        }
    }
    
    @Transactional
    public void finalizeBooking(Long roomId, Long bookingId, LocalDate startDate, LocalDate endDate) {
        log.info("Finalizing booking {} for room {}", bookingId, roomId);
        
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
        
        RoomBooking roomBooking = new RoomBooking();
        roomBooking.setRoomId(roomId);
        roomBooking.setStartDate(startDate);
        roomBooking.setEndDate(endDate);
        roomBooking.setBookingId(bookingId);
        roomBookingRepository.save(roomBooking);
        
        room.setTimesBooked(room.getTimesBooked() + 1);
        room.setLockedUntil(null);
        room.setLockRequestId(null);
        roomRepository.save(room);
        
        log.info("Booking {} finalized for room {}, times_booked now {}", bookingId, roomId, room.getTimesBooked());
    }
    
    @Transactional
    public void cancelBooking(Long bookingId) {
        log.info("Cancelling booking {}", bookingId);
        
        RoomBooking roomBooking = roomBookingRepository.findByBookingId(bookingId);
        if (roomBooking != null) {
            Room room = roomRepository.findById(roomBooking.getRoomId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
            
            roomBookingRepository.delete(roomBooking);
            
            if (room.getTimesBooked() > 0) {
                room.setTimesBooked(room.getTimesBooked() - 1);
            }
            roomRepository.save(room);
            
            log.info("Booking {} cancelled, times_booked now {}", bookingId, room.getTimesBooked());
        }
    }
    
    private RoomDto toDto(Room room) {
        return new RoomDto(room.getId(), room.getHotelId(), room.getNumber(), 
                          room.getAvailable(), room.getTimesBooked());
    }
}

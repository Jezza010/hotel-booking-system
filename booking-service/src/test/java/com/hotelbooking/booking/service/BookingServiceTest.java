package com.hotelbooking.booking.service;

import com.hotelbooking.booking.dto.BookingDto;
import com.hotelbooking.booking.dto.CreateBookingRequest;
import com.hotelbooking.booking.dto.RoomDto;
import com.hotelbooking.booking.entity.Booking;
import com.hotelbooking.booking.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {
    
    @Mock
    private BookingRepository bookingRepository;
    
    @Mock
    private HotelServiceClient hotelServiceClient;
    
    @InjectMocks
    private BookingService bookingService;
    
    private Booking booking;
    private CreateBookingRequest createRequest;
    
    @BeforeEach
    void setUp() {
        booking = new Booking();
        booking.setId(1L);
        booking.setUserId(1L);
        booking.setRoomId(1L);
        booking.setStartDate(LocalDate.now().plusDays(1));
        booking.setEndDate(LocalDate.now().plusDays(3));
        booking.setStatus(Booking.BookingStatus.PENDING);
        booking.setRequestId("test-request-id");
        
        createRequest = new CreateBookingRequest();
        createRequest.setRoomId(1L);
        createRequest.setStartDate(LocalDate.now().plusDays(1));
        createRequest.setEndDate(LocalDate.now().plusDays(3));
        createRequest.setRequestId("test-request-id");
    }
    
    @Test
    void testCreateBooking_Success() {
        when(bookingRepository.findByRequestId("test-request-id")).thenReturn(Optional.empty());
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);
        
        doNothing().when(hotelServiceClient).confirmAvailability(any(), any(), any());
        
        BookingDto result = bookingService.createBooking(1L, createRequest, "jwt-token");
        
        assertNotNull(result);
        assertEquals(Booking.BookingStatus.CONFIRMED, result.getStatus());
        verify(bookingRepository, times(2)).save(any(Booking.class));
    }
    
    @Test
    void testCreateBooking_IdempotencyCheck() {
        when(bookingRepository.findByRequestId("test-request-id")).thenReturn(Optional.of(booking));
        
        assertThrows(ResponseStatusException.class, 
                () -> bookingService.createBooking(1L, createRequest, "jwt-token"));
        verify(bookingRepository, never()).save(any(Booking.class));
    }
    
    @Test
    void testGetUserBookings() {
        Booking booking2 = new Booking();
        booking2.setId(2L);
        booking2.setUserId(1L);
        
        when(bookingRepository.findByUserId(1L)).thenReturn(Arrays.asList(booking, booking2));
        
        List<BookingDto> result = bookingService.getUserBookings(1L);
        
        assertNotNull(result);
        assertEquals(2, result.size());
    }
    
    @Test
    void testGetBooking_Success() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        
        BookingDto result = bookingService.getBooking(1L, 1L);
        
        assertNotNull(result);
        assertEquals(1L, result.getId());
    }
    
    @Test
    void testGetBooking_AccessDenied() {
        booking.setUserId(2L);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        
        assertThrows(ResponseStatusException.class, 
                () -> bookingService.getBooking(1L, 1L));
    }
}

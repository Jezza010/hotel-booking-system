package com.hotelbooking.hotel.service;

import com.hotelbooking.hotel.dto.ConfirmAvailabilityRequest;
import com.hotelbooking.hotel.dto.RoomDto;
import com.hotelbooking.hotel.entity.Room;
import com.hotelbooking.hotel.repository.RoomBookingRepository;
import com.hotelbooking.hotel.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {
    
    @Mock
    private RoomRepository roomRepository;
    
    @Mock
    private RoomBookingRepository roomBookingRepository;
    
    @InjectMocks
    private RoomService roomService;
    
    private Room room;
    private RoomDto roomDto;
    
    @BeforeEach
    void setUp() {
        room = new Room();
        room.setId(1L);
        room.setHotelId(1L);
        room.setNumber("101");
        room.setAvailable(true);
        room.setTimesBooked(0);
        
        roomDto = new RoomDto();
        roomDto.setHotelId(1L);
        roomDto.setNumber("101");
        roomDto.setAvailable(true);
    }
    
    @Test
    void testCreateRoom() {
        when(roomRepository.save(any(Room.class))).thenReturn(room);
        
        RoomDto result = roomService.createRoom(roomDto);
        
        assertNotNull(result);
        assertEquals(room.getId(), result.getId());
        assertEquals(room.getNumber(), result.getNumber());
        verify(roomRepository, times(1)).save(any(Room.class));
    }
    
    @Test
    void testConfirmAvailability_Success() {
        ConfirmAvailabilityRequest request = new ConfirmAvailabilityRequest();
        request.setStartDate(LocalDate.now().plusDays(1));
        request.setEndDate(LocalDate.now().plusDays(3));
        request.setRequestId("test-request-id");
        request.setBookingId(1L);
        
        when(roomRepository.findByIdWithLock(1L)).thenReturn(room);
        when(roomBookingRepository.existsOverlappingBooking(any(), any(), any())).thenReturn(false);
        when(roomRepository.save(any(Room.class))).thenReturn(room);
        
        assertDoesNotThrow(() -> roomService.confirmAvailability(1L, request));
        verify(roomRepository, times(1)).save(any(Room.class));
    }
    
    @Test
    void testConfirmAvailability_RoomNotFound() {
        ConfirmAvailabilityRequest request = new ConfirmAvailabilityRequest();
        request.setStartDate(LocalDate.now().plusDays(1));
        request.setEndDate(LocalDate.now().plusDays(3));
        
        when(roomRepository.findByIdWithLock(1L)).thenReturn(null);
        
        assertThrows(ResponseStatusException.class, 
                () -> roomService.confirmAvailability(1L, request));
    }
    
    @Test
    void testConfirmAvailability_RoomNotAvailable() {
        room.setAvailable(false);
        ConfirmAvailabilityRequest request = new ConfirmAvailabilityRequest();
        request.setStartDate(LocalDate.now().plusDays(1));
        request.setEndDate(LocalDate.now().plusDays(3));
        
        when(roomRepository.findByIdWithLock(1L)).thenReturn(room);
        
        assertThrows(ResponseStatusException.class, 
                () -> roomService.confirmAvailability(1L, request));
    }
    
    @Test
    void testGetRecommendedRooms() {
        Room room2 = new Room();
        room2.setId(2L);
        room2.setTimesBooked(5);
        room.setTimesBooked(2);
        
        when(roomRepository.findAvailableRoomsOrderedByTimesBooked())
                .thenReturn(Arrays.asList(room, room2));
        
        List<RoomDto> result = roomService.getRecommendedRooms();
        
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.get(0).getTimesBooked() <= result.get(1).getTimesBooked());
    }
}

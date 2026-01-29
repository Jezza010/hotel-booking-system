package com.hotelbooking.hotel.service;

import com.hotelbooking.hotel.dto.HotelDto;
import com.hotelbooking.hotel.entity.Hotel;
import com.hotelbooking.hotel.repository.HotelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HotelServiceTest {
    
    @Mock
    private HotelRepository hotelRepository;
    
    @InjectMocks
    private HotelService hotelService;
    
    private Hotel hotel;
    private HotelDto hotelDto;
    
    @BeforeEach
    void setUp() {
        hotel = new Hotel();
        hotel.setId(1L);
        hotel.setName("Test Hotel");
        hotel.setAddress("123 Test Street");
        
        hotelDto = new HotelDto();
        hotelDto.setName("Test Hotel");
        hotelDto.setAddress("123 Test Street");
    }
    
    @Test
    void testCreateHotel() {
        when(hotelRepository.save(any(Hotel.class))).thenReturn(hotel);
        
        HotelDto result = hotelService.createHotel(hotelDto);
        
        assertNotNull(result);
        assertEquals(hotel.getId(), result.getId());
        assertEquals(hotel.getName(), result.getName());
        assertEquals(hotel.getAddress(), result.getAddress());
        verify(hotelRepository, times(1)).save(any(Hotel.class));
    }
    
    @Test
    void testGetAllHotels() {
        Hotel hotel2 = new Hotel();
        hotel2.setId(2L);
        hotel2.setName("Another Hotel");
        hotel2.setAddress("456 Another Street");
        
        when(hotelRepository.findAll()).thenReturn(Arrays.asList(hotel, hotel2));
        
        List<HotelDto> result = hotelService.getAllHotels();
        
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(hotel.getId(), result.get(0).getId());
        assertEquals(hotel2.getId(), result.get(1).getId());
        verify(hotelRepository, times(1)).findAll();
    }
}

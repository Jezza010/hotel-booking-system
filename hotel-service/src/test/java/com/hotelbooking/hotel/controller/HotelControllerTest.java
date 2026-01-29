package com.hotelbooking.hotel.controller;

import com.hotelbooking.hotel.dto.HotelDto;
import com.hotelbooking.hotel.service.HotelService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(HotelController.class)
class HotelControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private HotelService hotelService;
    
    @Test
    @WithMockUser(roles = "ADMIN")
    void testCreateHotel() throws Exception {
        HotelDto hotelDto = new HotelDto();
        hotelDto.setId(1L);
        hotelDto.setName("Test Hotel");
        hotelDto.setAddress("123 Test Street");
        
        when(hotelService.createHotel(any(HotelDto.class))).thenReturn(hotelDto);
        
        mockMvc.perform(post("/api/hotels")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Hotel\",\"address\":\"123 Test Street\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("Test Hotel"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetAllHotels() throws Exception {
        HotelDto hotel1 = new HotelDto(1L, "Hotel 1", "Address 1");
        HotelDto hotel2 = new HotelDto(2L, "Hotel 2", "Address 2");
        List<HotelDto> hotels = Arrays.asList(hotel1, hotel2);
        
        when(hotelService.getAllHotels()).thenReturn(hotels);
        
        mockMvc.perform(get("/api/hotels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Hotel 1"));
    }
}

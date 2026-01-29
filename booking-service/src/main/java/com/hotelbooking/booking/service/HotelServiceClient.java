package com.hotelbooking.booking.service;

import com.hotelbooking.booking.dto.ConfirmAvailabilityRequest;
import com.hotelbooking.booking.dto.ReleaseRequest;
import com.hotelbooking.booking.dto.RoomDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class HotelServiceClient {
    
    private final RestTemplate restTemplate;
    
    @Value("${hotel.service.url:http://hotel-service}")
    private String hotelServiceUrl;
    
    public List<RoomDto> getRecommendedRooms() {
        try {
            String url = hotelServiceUrl + "/api/rooms/recommend";
            ResponseEntity<List<RoomDto>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<List<RoomDto>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("Error fetching recommended rooms", e);
            throw new RuntimeException("Failed to fetch recommended rooms", e);
        }
    }
    
    public void confirmAvailability(Long roomId, ConfirmAvailabilityRequest request, String jwtToken) {
        String url = hotelServiceUrl + "/api/rooms/" + roomId + "/confirm-availability";
        
        HttpHeaders headers = new HttpHeaders();
        if (jwtToken != null) {
            headers.setBearerAuth(jwtToken);
        }
        
        HttpEntity<ConfirmAvailabilityRequest> entity = new HttpEntity<>(request, headers);
        
        try {
            restTemplate.exchange(url, HttpMethod.POST, entity, Void.class);
            log.info("Room {} availability confirmed", roomId);
        } catch (HttpClientErrorException e) {
            log.error("Error confirming availability for room {}: {}", roomId, e.getMessage());
            throw new RuntimeException("Failed to confirm availability: " + e.getMessage(), e);
        } catch (ResourceAccessException e) {
            log.error("Timeout or connection error confirming availability for room {}", roomId);
            throw new RuntimeException("Timeout confirming availability", e);
        }
    }
    
    public void releaseRoom(Long roomId, ReleaseRequest request) {
        String url = hotelServiceUrl + "/api/rooms/" + roomId + "/release";
        
        HttpEntity<ReleaseRequest> entity = new HttpEntity<>(request);
        
        try {
            restTemplate.exchange(url, HttpMethod.POST, entity, Void.class);
            log.info("Room {} released", roomId);
        } catch (Exception e) {
            log.error("Error releasing room {}: {}", roomId, e.getMessage());
        }
    }
    
    public void finalizeBooking(Long roomId, Long bookingId, java.time.LocalDate startDate, 
                                java.time.LocalDate endDate, String jwtToken) {
        String url = hotelServiceUrl + "/api/rooms/" + roomId + "/finalize";
        
        HttpHeaders headers = new HttpHeaders();
        headers.set("Content-Type", "application/json");
        if (jwtToken != null) {
            headers.setBearerAuth(jwtToken);
        }
        
        com.hotelbooking.booking.dto.FinalizeBookingRequest request = 
            new com.hotelbooking.booking.dto.FinalizeBookingRequest(bookingId, startDate, endDate);
        
        HttpEntity<com.hotelbooking.booking.dto.FinalizeBookingRequest> entity = 
            new HttpEntity<>(request, headers);
        
        try {
            restTemplate.exchange(url, HttpMethod.POST, entity, Void.class);
            log.info("Booking {} finalized for room {}", bookingId, roomId);
        } catch (Exception e) {
            log.error("Error finalizing booking {} for room {}: {}", bookingId, roomId, e.getMessage());
            throw new RuntimeException("Failed to finalize booking", e);
        }
    }
    
    public void cancelBooking(Long bookingId) {
        String url = hotelServiceUrl + "/api/rooms/cancel/" + bookingId;
        
        HttpEntity<Void> entity = new HttpEntity<>(null);
        
        try {
            restTemplate.exchange(url, HttpMethod.POST, entity, Void.class);
            log.info("Booking {} cancelled in Hotel Service", bookingId);
        } catch (Exception e) {
            log.error("Error cancelling booking {} in Hotel Service: {}", bookingId, e.getMessage());
        }
    }
}

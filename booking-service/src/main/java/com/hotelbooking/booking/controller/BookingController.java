package com.hotelbooking.booking.controller;

import com.hotelbooking.booking.dto.BookingDto;
import com.hotelbooking.booking.dto.CreateBookingRequest;
import com.hotelbooking.booking.service.BookingService;
import com.hotelbooking.booking.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/booking")
@RequiredArgsConstructor
@Tag(name = "Bookings", description = "Booking management API")
public class BookingController {
    
    private final BookingService bookingService;
    private final UserService userService;
    
    @PostMapping
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Create booking", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<BookingDto> createBooking(@RequestBody CreateBookingRequest request,
                                                    Authentication authentication) {
        String username = authentication.getName();
        Long userId = userService.findByUsername(username).getId();
        
        String jwtToken = extractJwtToken(authentication);
        BookingDto booking = bookingService.createBooking(userId, request, jwtToken);
        return ResponseEntity.ok(booking);
    }
    
    @GetMapping("/bookings")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Get user's booking history", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<BookingDto>> getUserBookings(Authentication authentication) {
        String username = authentication.getName();
        Long userId = userService.findByUsername(username).getId();
        
        List<BookingDto> bookings = bookingService.getUserBookings(userId);
        return ResponseEntity.ok(bookings);
    }
    
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Get booking by ID", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<BookingDto> getBooking(@PathVariable Long id, 
                                                  Authentication authentication) {
        String username = authentication.getName();
        Long userId = userService.findByUsername(username).getId();
        
        BookingDto booking = bookingService.getBooking(id, userId);
        return ResponseEntity.ok(booking);
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Cancel booking", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> cancelBooking(@PathVariable Long id, 
                                             Authentication authentication) {
        String username = authentication.getName();
        Long userId = userService.findByUsername(username).getId();
        
        bookingService.cancelBooking(id, userId);
        return ResponseEntity.noContent().build();
    }
    
    private String extractJwtToken(Authentication authentication) {
        if (authentication instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken) {
            org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken jwtAuth = 
                (org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken) authentication;
            return jwtAuth.getToken().getTokenValue();
        }
        return null;
    }
}

package com.hotelbooking.hotel.controller;

import com.hotelbooking.hotel.dto.ConfirmAvailabilityRequest;
import com.hotelbooking.hotel.dto.ReleaseRequest;
import com.hotelbooking.hotel.dto.RoomDto;
import com.hotelbooking.hotel.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@Tag(name = "Rooms", description = "Room management API")
public class RoomController {
    
    private final RoomService roomService;
    
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create room", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<RoomDto> createRoom(@RequestBody RoomDto roomDto) {
        RoomDto created = roomService.createRoom(roomDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
    
    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Get available rooms", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<RoomDto>> getAvailableRooms() {
        List<RoomDto> rooms = roomService.getAvailableRooms();
        return ResponseEntity.ok(rooms);
    }
    
    @GetMapping("/recommend")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Get recommended rooms (sorted by times_booked)", 
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<RoomDto>> getRecommendedRooms() {
        List<RoomDto> rooms = roomService.getRecommendedRooms();
        return ResponseEntity.ok(rooms);
    }
    
    @PostMapping("/{id}/confirm-availability")
    @Operation(summary = "Confirm room availability (internal endpoint)")
    public ResponseEntity<Void> confirmAvailability(@PathVariable Long id, 
                                                     @RequestBody ConfirmAvailabilityRequest request) {
        roomService.confirmAvailability(id, request);
        return ResponseEntity.ok().build();
    }
    
    @PostMapping("/{id}/release")
    @Operation(summary = "Release room lock (internal endpoint)")
    public ResponseEntity<Void> releaseRoom(@PathVariable Long id, 
                                             @RequestBody ReleaseRequest request) {
        roomService.releaseRoom(id, request);
        return ResponseEntity.ok().build();
    }
    
    @PostMapping("/{id}/finalize")
    @Operation(summary = "Finalize booking (internal endpoint)")
    public ResponseEntity<Void> finalizeBooking(@PathVariable Long id, 
                                                @RequestBody com.hotelbooking.hotel.dto.FinalizeBookingRequest request) {
        roomService.finalizeBooking(id, request.getBookingId(), request.getStartDate(), request.getEndDate());
        return ResponseEntity.ok().build();
    }
    
    @PostMapping("/cancel/{bookingId}")
    @Operation(summary = "Cancel booking (internal endpoint)")
    public ResponseEntity<Void> cancelBooking(@PathVariable Long bookingId) {
        roomService.cancelBooking(bookingId);
        return ResponseEntity.ok().build();
    }
}

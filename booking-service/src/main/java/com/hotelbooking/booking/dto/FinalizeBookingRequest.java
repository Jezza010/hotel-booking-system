package com.hotelbooking.booking.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FinalizeBookingRequest {
    private Long bookingId;
    private LocalDate startDate;
    private LocalDate endDate;
}

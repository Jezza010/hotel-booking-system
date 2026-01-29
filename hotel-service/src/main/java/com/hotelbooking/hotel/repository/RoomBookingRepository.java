package com.hotelbooking.hotel.repository;

import com.hotelbooking.hotel.entity.RoomBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

@Repository
public interface RoomBookingRepository extends JpaRepository<RoomBooking, Long> {
    
    @Query("SELECT COUNT(rb) > 0 FROM RoomBooking rb WHERE rb.roomId = :roomId " +
           "AND rb.startDate < :endDate AND rb.endDate > :startDate")
    boolean existsOverlappingBooking(@Param("roomId") Long roomId, 
                                     @Param("startDate") LocalDate startDate, 
                                     @Param("endDate") LocalDate endDate);
    
    RoomBooking findByBookingId(Long bookingId);
    
    void deleteByBookingId(Long bookingId);
}

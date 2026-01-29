package com.hotelbooking.hotel.repository;

import com.hotelbooking.hotel.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {
    
    List<Room> findByHotelId(Long hotelId);
    
    @Query("SELECT r FROM Room r WHERE r.available = true ORDER BY r.timesBooked ASC, r.id ASC")
    List<Room> findAvailableRoomsOrderedByTimesBooked();
    
    @Query("SELECT r FROM Room r WHERE r.available = true")
    List<Room> findAvailableRooms();
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Room r WHERE r.id = :id")
    Room findByIdWithLock(@Param("id") Long id);
    
    @Query("SELECT COUNT(rb) > 0 FROM RoomBooking rb WHERE rb.roomId = :roomId " +
           "AND rb.startDate < :endDate AND rb.endDate > :startDate")
    boolean isRoomBooked(@Param("roomId") Long roomId, 
                        @Param("startDate") LocalDate startDate, 
                        @Param("endDate") LocalDate endDate);
}

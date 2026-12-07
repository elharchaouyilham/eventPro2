package com.example.eventPro2.repository;

import com.example.eventPro2.entity.Ticket;
import com.example.eventPro2.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TicketRepository
        extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByCode(String code);

    boolean existsByCode(String code);

    List<Ticket> findByReservationLine_Reservation_Id(Long reservationId);

    List<Ticket> findByReservationLine_Reservation_Client_Id(Long clientId);

    Optional<Ticket> findByReservationLine_Id(Long reservationLineId);

    boolean existsByReservationLine_Id(Long reservationLineId);

    List<Ticket> findByStatus(TicketStatus status);

    long countByReservationLine_Reservation_Id(Long reservationId);
    
}

package com.example.eventPro2.repository;

import com.example.eventPro2.entity.Refund;
import com.example.eventPro2.enums.RefundStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RefundRepository
        extends JpaRepository<Refund, Long> {

    List<Refund> findByPayment_Id(Long paymentId);

    List<Refund> findByStatus(RefundStatus status);
}

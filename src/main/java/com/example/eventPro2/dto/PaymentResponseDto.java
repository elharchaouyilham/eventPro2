package com.example.eventPro2.dto;

import com.example.eventPro2.enums.PaymentStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder
public class PaymentResponseDto {

    private Long id;
    private String reference;
    private BigDecimal amount;
    private Instant paymentDate;
    private PaymentStatus status;
    private Long reservationId;
}
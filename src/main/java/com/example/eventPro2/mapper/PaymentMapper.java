package com.example.eventPro2.mapper;

import com.example.eventPro2.dto.PaymentRequestDto;
import com.example.eventPro2.dto.PaymentResponseDto;
import com.example.eventPro2.entity.Payment;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(source = "reservation.id", target = "reservationId")
    PaymentResponseDto toResponse(Payment payment);

    List<PaymentResponseDto> toResponseList(List<Payment> payments);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "reservation", ignore = true)
    @Mapping(target = "reference", ignore = true)
    @Mapping(target = "paymentDate", ignore = true)
    @Mapping(target = "status", ignore = true)
    Payment toEntity(PaymentRequestDto request);
}
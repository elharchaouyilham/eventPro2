package com.example.eventPro2.mapper;

import com.example.eventPro2.dto.ReservationResponseDto;
import com.example.eventPro2.entity.Reservation;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ReservationMapper {

    @Mapping(source = "client.id", target = "clientId")
    ReservationResponseDto toResponse(Reservation reservation);

    List<ReservationResponseDto> toResponseList(
            List<Reservation> reservations);
}
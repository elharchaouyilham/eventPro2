package com.example.eventPro2.mapper;

import com.example.eventPro2.dto.EventCreateRequestDto;
import com.example.eventPro2.dto.EventResponseDto;
import com.example.eventPro2.dto.EventUpdateRequestDto;
import com.example.eventPro2.entity.Event;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface EventMapper {

    @Mapping(source = "organizer.id", target = "organizerId")
    EventResponseDto toResponse(Event event);

    List<EventResponseDto> toResponseList(List<Event> events);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "organizer", ignore = true)
    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "status", ignore = true)
    Event toEntity(EventCreateRequestDto request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "organizer", ignore = true)
    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "status", ignore = true)
    Event toEntity(EventUpdateRequestDto request);
}
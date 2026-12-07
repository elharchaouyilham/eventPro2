package com.example.eventPro2.mapper;

import com.example.eventPro2.dto.TicketCategoryResponseDto;
import com.example.eventPro2.entity.TicketCategoriesPerEvent;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface TicketCategoryMapper {

    @Mapping(source = "event.id", target = "eventId")
    @Mapping(source = "category.id", target = "categoryId")
    @Mapping(source = "category.name", target = "categoryName")
    TicketCategoryResponseDto toResponse(
            TicketCategoriesPerEvent eventCategory);

    List<TicketCategoryResponseDto> toResponseList(
            List<TicketCategoriesPerEvent> eventCategories);
}

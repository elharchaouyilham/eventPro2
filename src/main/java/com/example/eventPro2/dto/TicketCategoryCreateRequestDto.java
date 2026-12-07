package com.example.eventPro2.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TicketCategoryCreateRequestDto {

    @NotBlank(message = "Le nom de la catégorie est obligatoire")
    private String name;
}

package com.example.eventPro2.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class OrganizerResponseDto {

    private Long id;
    private String name;
    private String email;
    private String organisationName;
}

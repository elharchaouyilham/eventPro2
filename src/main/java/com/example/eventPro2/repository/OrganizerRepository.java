package com.example.eventPro2.repository;

import com.example.eventPro2.entity.Organizer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizerRepository
        extends JpaRepository<Organizer, Long> {

    boolean existsByEmail(String email);
}

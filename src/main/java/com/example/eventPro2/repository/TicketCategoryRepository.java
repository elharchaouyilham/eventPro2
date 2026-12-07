package com.example.eventPro2.repository;

import com.example.eventPro2.entity.TicketCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketCategoryRepository
        extends JpaRepository<TicketCategory, Long> {
}
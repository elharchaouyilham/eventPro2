package com.example.eventPro2.repository;

import com.example.eventPro2.entity.Event;
import com.example.eventPro2.enums.EventStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventRepository
        extends JpaRepository<Event, Long> {

    List<Event> findByStatus(EventStatus status);
}
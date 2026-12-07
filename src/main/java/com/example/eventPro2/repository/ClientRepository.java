package com.example.eventPro2.repository;

import com.example.eventPro2.entity.Client;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientRepository
        extends JpaRepository<Client, Long> {

    boolean existsByEmail(String email);
}

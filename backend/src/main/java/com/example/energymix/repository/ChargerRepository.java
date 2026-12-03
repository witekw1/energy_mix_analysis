package com.example.energymix.repository;

import com.example.energymix.entity.Charger;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ChargerRepository extends JpaRepository<Charger, UUID> {
}

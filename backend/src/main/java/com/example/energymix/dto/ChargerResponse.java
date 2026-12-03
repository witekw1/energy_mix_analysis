package com.example.energymix.dto;

import com.example.energymix.entity.Charger;

import java.util.UUID;

public record ChargerResponse(UUID id, String name, String location) {
    public static ChargerResponse from(Charger charger) {
        return new ChargerResponse(charger.getId(), charger.getName(), charger.getLocation());
    }
}

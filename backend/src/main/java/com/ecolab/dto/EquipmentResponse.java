package com.ecolab.dto;

import com.ecolab.domain.Equipment;
import com.ecolab.domain.EquipmentType;
import com.ecolab.domain.PowerStatus;

import java.time.Instant;

/** Représentation d'un équipement renvoyée par l'API (on n'expose jamais l'entité JPA directement). */
public record EquipmentResponse(
        Long id,
        String name,
        EquipmentType type,
        String room,
        String bench,
        int powerWatts,
        int sleepWatts,
        PowerStatus status,
        int currentPowerWatts,
        Instant updatedAt) {

    public static EquipmentResponse from(Equipment e) {
        return new EquipmentResponse(
                e.getId(), e.getName(), e.getType(), e.getRoom(), e.getBench(),
                e.getPowerWatts(), e.getSleepWatts(), e.getStatus(), e.currentPowerWatts(),
                e.getUpdatedAt());
    }
}

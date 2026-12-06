package com.ecolab.dto;

import com.ecolab.domain.EquipmentType;
import jakarta.validation.constraints.*;

/** Corps de POST et PUT /api/equipment. */
public record EquipmentRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull EquipmentType type,
        @NotBlank @Size(max = 50) String room,
        @Size(max = 50) String bench,
        @NotNull @Positive Integer powerWatts,
        @NotNull @PositiveOrZero Integer sleepWatts) {

    /** Règle inter-champs : la veille ne peut pas consommer plus que la marche. */
    @AssertTrue(message = "sleepWatts doit être inférieur ou égal à powerWatts")
    public boolean isSleepWattsValid() {
        return powerWatts == null || sleepWatts == null || sleepWatts <= powerWatts;
    }
}

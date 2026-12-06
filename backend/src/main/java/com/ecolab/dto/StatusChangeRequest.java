package com.ecolab.dto;

import com.ecolab.domain.PowerStatus;
import jakarta.validation.constraints.NotNull;

/** Corps de PATCH /api/equipment/{id}/status. */
public record StatusChangeRequest(@NotNull PowerStatus status) {
}

package com.ecolab.dto;

import com.ecolab.domain.EquipmentType;
import com.ecolab.domain.PowerStatus;

/** Filtres optionnels de GET /api/equipment (liés aux paramètres de requête ?search=&type=&room=&status=). */
public record EquipmentFilter(String search, EquipmentType type, String room, PowerStatus status) {
}

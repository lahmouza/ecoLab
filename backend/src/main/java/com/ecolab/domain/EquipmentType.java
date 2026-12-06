package com.ecolab.domain;

/**
 * Catégories d'équipements.
 * Toute nouvelle valeur doit aussi être ajoutée à la contrainte ck_equipment_type (nouvelle migration).
 */
public enum EquipmentType {
    OSCILLOSCOPE,
    POWER_SUPPLY,
    SIGNAL_GENERATOR,
    MULTIMETER,
    SOLDERING_STATION,
    PC,
    SERVER,
    NETWORK_SWITCH,
    PRINTER_3D,
    OVEN,
    OTHER
}

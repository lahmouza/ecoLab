package com.ecolab.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/**
 * Équipement de laboratoire.
 * Pas de setters publics : l'état ne change que via des méthodes métier
 * (update, changeStatus) qui garantissent les règles (ex. sleepWatts <= powerWatts).
 */
@Entity
@Table(name = "equipment")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // requis par JPA, inaccessible au reste du code
public class Equipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EquipmentType type;

    @Column(nullable = false, length = 50)
    private String room;

    @Column(length = 50)
    private String bench;

    @Column(name = "power_watts", nullable = false)
    private int powerWatts;

    @Column(name = "sleep_watts", nullable = false)
    private int sleepWatts;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PowerStatus status = PowerStatus.ON;

    /** Verrouillage optimiste : deux mises à jour simultanées → la seconde échoue au lieu d'écraser la première. */
    @Version
    private long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Equipment(String name, EquipmentType type, String room, String bench, int powerWatts, int sleepWatts) {
        update(name, type, room, bench, powerWatts, sleepWatts);
    }

    public void update(String name, EquipmentType type, String room, String bench, int powerWatts, int sleepWatts) {
        if (powerWatts <= 0) {
            throw new IllegalArgumentException("powerWatts doit être > 0");
        }
        if (sleepWatts < 0 || sleepWatts > powerWatts) {
            throw new IllegalArgumentException("sleepWatts doit être entre 0 et powerWatts");
        }
        this.name = name.trim();
        this.type = type;
        this.room = room.trim();
        this.bench = (bench == null || bench.isBlank()) ? null : bench.trim();
        this.powerWatts = powerWatts;
        this.sleepWatts = sleepWatts;
    }

    /** @return true si l'état a réellement changé. */
    public boolean changeStatus(PowerStatus newStatus) {
        if (this.status == newStatus) {
            return false;
        }
        this.status = newStatus;
        return true;
    }

    /** Puissance consommée dans l'état actuel (W). */
    public int currentPowerWatts() {
        return switch (status) {
            case ON -> powerWatts;
            case SLEEP -> sleepWatts;
            case OFF -> 0;
        };
    }
}

package com.ecolab.repository;

import com.ecolab.domain.Equipment;
import com.ecolab.dto.EquipmentFilter;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/** Construit dynamiquement la clause WHERE selon les filtres renseignés (les filtres vides sont ignorés). */
public final class EquipmentSpecifications {

    private EquipmentSpecifications() {
    }

    public static Specification<Equipment> matching(EquipmentFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter.search() != null && !filter.search().isBlank()) {
                String pattern = "%" + escapeLike(filter.search().trim().toLowerCase()) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern, '\\'),
                        cb.like(cb.lower(root.get("room")), pattern, '\\'),
                        cb.like(cb.lower(root.get("bench")), pattern, '\\')));
            }
            if (filter.type() != null) {
                predicates.add(cb.equal(root.get("type"), filter.type()));
            }
            if (filter.room() != null && !filter.room().isBlank()) {
                predicates.add(cb.equal(root.get("room"), filter.room()));
            }
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    /** Échappe % et _ pour qu'une recherche "50%" ne soit pas interprétée comme un joker. */
    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}

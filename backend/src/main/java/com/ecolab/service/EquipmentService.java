package com.ecolab.service;

import com.ecolab.domain.Equipment;
import com.ecolab.domain.PowerStatus;
import com.ecolab.dto.EquipmentFilter;
import com.ecolab.dto.EquipmentRequest;
import com.ecolab.dto.EquipmentResponse;
import com.ecolab.dto.PageResponse;
import com.ecolab.exception.ConflictException;
import com.ecolab.exception.ResourceNotFoundException;
import com.ecolab.repository.EquipmentRepository;
import com.ecolab.repository.EquipmentSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Logique métier des équipements.
 * Lecture seule par défaut ; les méthodes d'écriture redéclarent @Transactional.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EquipmentService {

    private final EquipmentRepository repository;

    public PageResponse<EquipmentResponse> search(EquipmentFilter filter, Pageable pageable) {
        return PageResponse.from(
                repository.findAll(EquipmentSpecifications.matching(filter), pageable)
                        .map(EquipmentResponse::from));
    }

    public EquipmentResponse get(Long id) {
        return EquipmentResponse.from(findOrThrow(id));
    }

    @Transactional
    public EquipmentResponse create(EquipmentRequest req) {
        if (repository.existsByNameIgnoreCase(req.name().trim())) {
            throw new ConflictException("Un équipement nommé '" + req.name().trim() + "' existe déjà");
        }
        Equipment equipment = new Equipment(req.name(), req.type(), req.room(), req.bench(),
                req.powerWatts(), req.sleepWatts());
        // saveAndFlush : force l'INSERT maintenant pour renvoyer createdAt/updatedAt renseignés
        return EquipmentResponse.from(repository.saveAndFlush(equipment));
    }

    @Transactional
    public EquipmentResponse update(Long id, EquipmentRequest req) {
        Equipment equipment = findOrThrow(id);
        if (repository.existsByNameIgnoreCaseAndIdNot(req.name().trim(), id)) {
            throw new ConflictException("Un équipement nommé '" + req.name().trim() + "' existe déjà");
        }
        equipment.update(req.name(), req.type(), req.room(), req.bench(), req.powerWatts(), req.sleepWatts());
        return EquipmentResponse.from(repository.saveAndFlush(equipment));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(findOrThrow(id));
    }

    /**
     * Point d'entrée UNIQUE pour changer l'état d'un équipement (manuel ou scheduler).
     * L'étape 3 y ajoutera l'audit et l'historique des états.
     */
    @Transactional
    public EquipmentResponse changeStatus(Long id, PowerStatus newStatus) {
        Equipment equipment = findOrThrow(id);
        equipment.changeStatus(newStatus);
        return EquipmentResponse.from(repository.saveAndFlush(equipment));
    }

    private Equipment findOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Équipement", id));
    }
}

package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.*;
import edu.sst.campusequipmentlending.entity.*;
import edu.sst.campusequipmentlending.repository.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class EquipmentItemService {
    private final EquipmentItemRepository items;
    private final LendingDeskProfileRepository profiles;

    public EquipmentItemService(EquipmentItemRepository items, LendingDeskProfileRepository profiles) {
        this.items = items;
        this.profiles = profiles;
    }

    @Transactional
    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        EquipmentItem entity = new EquipmentItem();
        entity.setName(request.name().strip());
        entity.setDescription(request.description().strip());
        entity.setTags(FieldValues.tags(request.tags()));
        entity.setOwner(owner(request.ownerId()));
        return response(persist(entity));
    }

    public List<EquipmentItemResponse> findAll() {
        return items.findAll().stream().map(this::response).toList();
    }

    public EquipmentItemResponse findById(Long id) {
        return response(required(id));
    }

    @Transactional
    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem entity = required(id);
        entity.setName(request.name().strip());
        entity.setDescription(request.description().strip());
        entity.setTags(FieldValues.tags(request.tags()));
        entity.setOwner(owner(request.ownerId()));
        return response(persist(entity));
    }

    @Transactional
    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem entity = required(id);
        if (request.name() != null) {
            entity.setName(request.name().strip());
        }
        if (request.description() != null) {
            entity.setDescription(request.description().strip());
        }
        if (request.tags() != null) {
            entity.setTags(FieldValues.tags(request.tags()));
        }
        if (request.ownerId() != null) {
            entity.setOwner(owner(request.ownerId()));
        }
        return response(persist(entity));
    }

    public List<EquipmentItemResponse> searchByTag(String tag) {
        return items.findDistinctByTag(tag.strip()).stream().map(this::response).toList();
    }

    public List<EquipmentItemResponse> findByOwnerId(Long ownerId) {
        owner(ownerId);
        return items.findByOwner_Id(ownerId).stream().map(this::response).toList();
    }

    private LendingDeskProfile owner(Long ownerId) {
        return profiles.findById(ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Lending desk not found: " + ownerId));
    }

    private EquipmentItem required(Long id) {
        return items.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "EquipmentItem not found: " + id));
    }

    private EquipmentItem persist(EquipmentItem entity) {
        return items.saveAndFlush(entity);
    }

    private EquipmentItemResponse response(EquipmentItem entity) {
        return new EquipmentItemResponse(entity.getId(), entity.getName(), entity.getDescription(), Set.copyOf(entity.getTags()), entity.getOwner().getId());
    }
}

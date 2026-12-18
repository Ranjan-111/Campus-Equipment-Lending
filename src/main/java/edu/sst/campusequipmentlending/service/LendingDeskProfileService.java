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
public class LendingDeskProfileService {
    private final LendingDeskProfileRepository profiles;

    public LendingDeskProfileService(LendingDeskProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Transactional
    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        checkEmail(request.email(), null);
        LendingDeskProfile entity = new LendingDeskProfile();
        entity.setName(request.name().strip());
        entity.setEmail(FieldValues.email(request.email()));
        entity.setSummary(request.summary().strip());
        entity.setTags(FieldValues.tags(request.tags()));
        return response(persist(entity));
    }

    public List<LendingDeskProfileResponse> findAll() {
        return profiles.findAll().stream().map(this::response).toList();
    }

    public LendingDeskProfileResponse findById(Long id) {
        return response(required(id));
    }

    @Transactional
    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile entity = required(id);
        checkEmail(request.email(), id);
        entity.setName(request.name().strip());
        entity.setEmail(FieldValues.email(request.email()));
        entity.setSummary(request.summary().strip());
        entity.setTags(FieldValues.tags(request.tags()));
        return response(persist(entity));
    }

    @Transactional
    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile entity = required(id);
        if (request.email() != null) {
            checkEmail(request.email(), id);
        }
        if (request.name() != null) {
            entity.setName(request.name().strip());
        }
        if (request.email() != null) {
            entity.setEmail(FieldValues.email(request.email()));
        }
        if (request.summary() != null) {
            entity.setSummary(request.summary().strip());
        }
        if (request.tags() != null) {
            entity.setTags(FieldValues.tags(request.tags()));
        }
        return response(persist(entity));
    }

    public List<LendingDeskProfileResponse> searchByTag(String tag) {
        return profiles.findDistinctByTag(tag.strip()).stream().map(this::response).toList();
    }

    private LendingDeskProfile required(Long id) {
        return profiles.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "LendingDeskProfile not found: " + id));
    }

    private void checkEmail(String email, Long id) {
        profiles.findByEmailIgnoreCase(FieldValues.email(email)).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already registered");
            }
        });
    }

    private LendingDeskProfile persist(LendingDeskProfile entity) {
        // Flush here so the database constraint also catches simultaneous duplicate writes.
        try {
            return profiles.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already registered", exception);
        }
    }

    private LendingDeskProfileResponse response(LendingDeskProfile entity) {
        return new LendingDeskProfileResponse(entity.getId(), entity.getName(), entity.getEmail(), entity.getSummary(), Set.copyOf(entity.getTags()));
    }
}

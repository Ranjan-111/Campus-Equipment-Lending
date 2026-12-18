package edu.sst.campusequipmentlending.controller;

import edu.sst.campusequipmentlending.dto.*;
import edu.sst.campusequipmentlending.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

/** One controller for today's lab; the two resources retain separate service layers. */
@RestController
@RequestMapping("/api")
public class CampusEquipmentLendingController {
    private final LendingDeskProfileService profiles;
    private final EquipmentItemService items;

    public CampusEquipmentLendingController(LendingDeskProfileService profiles, EquipmentItemService items) {
        this.profiles = profiles;
        this.items = items;
    }

    @PostMapping("/profiles")
    public ResponseEntity<LendingDeskProfileResponse> createProfile(@Valid @RequestBody LendingDeskProfileCreateRequest request) {
        var response = profiles.create(request);
        return ResponseEntity.created(URI.create("/api/profiles/" + response.id())).body(response);
    }

    @GetMapping("/profiles")
    public List<LendingDeskProfileResponse> findAllProfiles() {
        return profiles.findAll();
    }

    @GetMapping("/profiles/{id}")
    public LendingDeskProfileResponse findProfileById(@PathVariable @Positive Long id) {
        return profiles.findById(id);
    }

    @PutMapping("/profiles/{id}")
    public LendingDeskProfileResponse replaceProfile(@PathVariable @Positive Long id,
            @Valid @RequestBody LendingDeskProfileReplaceRequest request) {
        return profiles.replace(id, request);
    }

    @PatchMapping("/profiles/{id}")
    public LendingDeskProfileResponse patchProfile(@PathVariable @Positive Long id,
            @Valid @RequestBody LendingDeskProfilePatchRequest request) {
        return profiles.patch(id, request);
    }

    @GetMapping("/profiles/search")
    public List<LendingDeskProfileResponse> searchProfilesByTag(@RequestParam @NotBlank @Size(max = 60) String tag) {
        return profiles.searchByTag(tag);
    }

    @PostMapping("/listings")
    public ResponseEntity<EquipmentItemResponse> createItem(@Valid @RequestBody EquipmentItemCreateRequest request) {
        var response = items.create(request);
        return ResponseEntity.created(URI.create("/api/listings/" + response.id())).body(response);
    }

    @GetMapping("/listings")
    public List<EquipmentItemResponse> findAllItems() {
        return items.findAll();
    }

    @GetMapping("/listings/{id}")
    public EquipmentItemResponse findItemById(@PathVariable @Positive Long id) {
        return items.findById(id);
    }

    @PutMapping("/listings/{id}")
    public EquipmentItemResponse replaceItem(@PathVariable @Positive Long id,
            @Valid @RequestBody EquipmentItemReplaceRequest request) {
        return items.replace(id, request);
    }

    @PatchMapping("/listings/{id}")
    public EquipmentItemResponse patchItem(@PathVariable @Positive Long id,
            @Valid @RequestBody EquipmentItemPatchRequest request) {
        return items.patch(id, request);
    }

    @GetMapping("/listings/search")
    public List<EquipmentItemResponse> searchItemsByTag(@RequestParam @NotBlank @Size(max = 60) String tag) {
        return items.searchByTag(tag);
    }

    @GetMapping("/listings/by-owner/{ownerId}")
    public List<EquipmentItemResponse> findByOwnerId(@PathVariable @Positive Long ownerId) {
        return items.findByOwnerId(ownerId);
    }
}

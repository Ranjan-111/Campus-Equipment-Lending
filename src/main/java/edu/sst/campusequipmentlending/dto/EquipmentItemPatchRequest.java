package edu.sst.campusequipmentlending.dto;

import java.util.Set;
import jakarta.validation.constraints.*;

public record EquipmentItemPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 120) String name,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 2000) String description,
        @Size(min = 1, max = 20) Set<@NotBlank @Size(max = 60) String> tags,
        @Positive Long ownerId) {}

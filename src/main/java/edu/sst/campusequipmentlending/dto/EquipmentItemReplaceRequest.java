package edu.sst.campusequipmentlending.dto;

import java.util.Set;
import jakarta.validation.constraints.*;

public record EquipmentItemReplaceRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 2000) String description,
        @NotNull @Size(min = 1, max = 20) Set<@NotBlank @Size(max = 60) String> tags,
        @NotNull @Positive Long ownerId) {}

package edu.sst.campusequipmentlending.dto;

import java.util.Set;
import jakarta.validation.constraints.*;

public record LendingDeskProfileReplaceRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 254) @Email String email,
        @NotBlank @Size(max = 1000) String summary,
        @NotNull @Size(min = 1, max = 20) Set<@NotBlank @Size(max = 60) String> tags) {}

package edu.sst.campusequipmentlending.dto;

import java.util.Set;
import jakarta.validation.constraints.*;

public record LendingDeskProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 120) String name,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 254) @Email String email,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 1000) String summary,
        @Size(min = 1, max = 20) Set<@NotBlank @Size(max = 60) String> tags) {}

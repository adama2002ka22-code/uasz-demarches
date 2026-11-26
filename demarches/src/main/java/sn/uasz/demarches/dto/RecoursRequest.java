package sn.uasz.demarches.dto;

import jakarta.validation.constraints.NotBlank;

public record RecoursRequest(@NotBlank String motif) {}

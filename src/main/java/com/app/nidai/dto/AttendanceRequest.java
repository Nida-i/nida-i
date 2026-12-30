package com.app.nidai.dto;

import com.app.nidai.entity.AttendanceStatus;

import jakarta.validation.constraints.NotNull;

public record AttendanceRequest(
    @NotNull(message = "La séance est obligatoire") Long courseSessionId,
    @NotNull(message = "Le statut est obligatoire") AttendanceStatus status
) {}

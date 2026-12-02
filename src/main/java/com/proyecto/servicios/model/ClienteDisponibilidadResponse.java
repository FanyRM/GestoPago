package com.proyecto.servicios.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ClienteDisponibilidadResponse(
        Boolean correoDisponible,
        Boolean telefonoDisponible) {
}

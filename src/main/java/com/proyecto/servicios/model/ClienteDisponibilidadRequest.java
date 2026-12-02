package com.proyecto.servicios.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ClienteDisponibilidadRequest {

    @Email(message = "Ingrese un correo electrónico válido")
    @Size(max = 100, message = "El correo electrónico debe tener máximo 100 caracteres")
    private String correoElectronico;

    @Min(value = 1, message = "La lada móvil debe ser mayor a cero")
    @Max(value = 999, message = "La lada móvil debe tener como máximo 3 dígitos")
    private Integer ladaMovil;

    @Pattern(regexp = "^\\d{7,15}$", message = "El teléfono debe contener entre 7 y 15 dígitos")
    private String telefonoMovil;

    @JsonIgnore
    @AssertTrue(message = "Proporcione la lada y el teléfono móvil juntos")
    public boolean isTelefonoCompleto() {
        boolean ladaProvided = ladaMovil != null;
        boolean telefonoProvided = telefonoMovil != null && !telefonoMovil.isBlank();
        return ladaProvided == telefonoProvided;
    }

    @JsonIgnore
    @AssertTrue(message = "Proporcione un correo o un teléfono para verificar")
    public boolean isCriterioValido() {
        return (correoElectronico != null && !correoElectronico.isBlank())
                || (ladaMovil != null && telefonoMovil != null && !telefonoMovil.isBlank());
    }
}

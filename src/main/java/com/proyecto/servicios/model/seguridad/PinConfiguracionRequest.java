package com.proyecto.servicios.model.seguridad;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PinConfiguracionRequest {

    @NotBlank(message = "El PIN transaccional es obligatorio")
    @Pattern(regexp = "^\\d{4}$", message = "El PIN transaccional debe tener exactamente 4 digitos numericos")
    private String pin;

    @Size(max = 128, message = "La contrasena no debe exceder 128 caracteres")
    private String password;
}

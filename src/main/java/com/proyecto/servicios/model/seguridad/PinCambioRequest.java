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
public class PinCambioRequest {

    @NotBlank(message = "La contrasena de acceso es obligatoria")
    @Size(max = 128, message = "La contrasena no debe exceder 128 caracteres")
    private String password;

    @NotBlank(message = "El codigo 2FA es obligatorio")
    @Pattern(regexp = "^\\d{6}$", message = "El codigo 2FA debe tener exactamente 6 digitos numericos")
    private String codigoTotp;

    @NotBlank(message = "El nuevo PIN transaccional es obligatorio")
    @Pattern(regexp = "^\\d{4}$", message = "El nuevo PIN debe tener exactamente 4 digitos numericos")
    private String nuevoPin;
}

package com.proyecto.servicios.model.seguridad;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TotpVerificationRequest {

    @NotBlank(message = "El token de desafio es obligatorio")
    @Size(min = 4, max = 128, message = "El token de desafio debe tener entre 4 y 128 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9_\\-]+$", message = "El token de desafio contiene caracteres especiales no permitidos")
    private String challengeToken;

    @NotBlank(message = "El codigo OTP es obligatorio")
    @Pattern(regexp = "^\\d{6}$", message = "El codigo OTP debe contener exactamente 6 digitos")
    private String codigo;
}


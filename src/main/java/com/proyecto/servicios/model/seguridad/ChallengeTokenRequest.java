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
public class ChallengeTokenRequest {

    @NotBlank(message = "El challengeToken es obligatorio")
    @Size(min = 4, max = 128, message = "El challengeToken tiene una longitud invalida")
    @Pattern(regexp = "^[a-zA-Z0-9_\\-]+$", message = "El challengeToken contiene caracteres especiales no permitidos")
    private String challengeToken;
}

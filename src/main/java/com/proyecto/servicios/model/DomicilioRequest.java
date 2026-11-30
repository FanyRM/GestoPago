package com.proyecto.servicios.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class DomicilioRequest {

    @NotNull(message = "El ID del cliente es obligatorio")
    @Positive(message = "El ID del cliente debe ser un número positivo")
    private Integer idCliente;

    @NotBlank(message = "La calle es obligatoria")
    @Size(min = 2, max = 100, message = "La calle debe tener entre 2 y 100 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ.,#\\-\\s]+$", message = "La calle contiene caracteres especiales no permitidos")
    private String calle;

    @NotBlank(message = "El número exterior es obligatorio")
    @Size(min = 1, max = 10, message = "El número exterior debe tener entre 1 y 10 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9\\-#/\\s]+$", message = "El número exterior solo permite letras, números, guiones y #")
    private String numeroExterior;

    @Size(max = 10, message = "El número interior debe tener máximo 10 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9\\-#/\\s]*$", message = "El número interior solo permite letras, números, guiones y #")
    private String numeroInterior;

    @NotBlank(message = "La colonia es obligatoria")
    @Size(min = 2, max = 100, message = "La colonia debe tener entre 2 y 100 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ.,\\-\\s]+$", message = "La colonia contiene caracteres especiales no permitidos")
    private String colonia;

    @NotBlank(message = "El municipio es obligatorio")
    @Size(min = 2, max = 100, message = "El municipio debe tener entre 2 y 100 caracteres")
    @Pattern(regexp = "^[a-zA-ZáéíóúÁÉÍÓÚñÑ.,\\-\\s]+$", message = "El municipio solo debe contener letras y espacios")
    private String municipio;

    @NotBlank(message = "El estado es obligatorio")
    @Size(min = 2, max = 100, message = "El estado debe tener entre 2 y 100 caracteres")
    @Pattern(regexp = "^[a-zA-ZáéíóúÁÉÍÓÚñÑ.,\\-\\s]+$", message = "El estado solo debe contener letras y espacios")
    private String estado;

    @NotBlank(message = "El código postal es obligatorio")
    @Pattern(regexp = "^\\d{5}$", message = "El código postal debe contener exactamente 5 dígitos")
    private String codigoPostal;

    @NotNull(message = "El ID del país es obligatorio")
    @Positive(message = "El ID del país debe ser un número positivo")
    private Integer idPais;

    @Size(min = 3, max = 100, message = "El país debe tener entre 3 y 100 caracteres")
    @Pattern(regexp = "^([a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]+)?$", message = "El país solo debe contener letras y espacios")
    private String pais;
}

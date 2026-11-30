package com.proyecto.servicios.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClienteConsultaRequest {

    @Positive(message = "El ID debe ser un número positivo si se proporciona")
    private Integer id;

    @Size(max = 50, message = "El nombre no debe exceder 50 caracteres")
    @Pattern(regexp = "^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]*$", message = "El nombre solo debe contener letras y espacios")
    private String nombre;

    @Size(max = 50, message = "El apellido paterno no debe exceder 50 caracteres")
    @Pattern(regexp = "^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]*$", message = "El apellido paterno solo debe contener letras y espacios")
    private String apellidoPaterno;

    @Size(max = 50, message = "El apellido materno no debe exceder 50 caracteres")
    @Pattern(regexp = "^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]*$", message = "El apellido materno solo debe contener letras y espacios")
    private String apellidoMaterno;

    @Size(max = 18, message = "La CURP no debe exceder 18 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9]*$", message = "La CURP solo permite caracteres alfanuméricos")
    private String curp;

    @Size(max = 13, message = "El RFC no debe exceder 13 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9ñÑ&]*$", message = "El RFC contiene caracteres especiales no permitidos")
    private String rfc;

    @Email(message = "Debe tener un formato de correo electrónico válido")
    @Size(max = 100, message = "El correo electrónico no debe exceder 100 caracteres")
    private String correoElectronico;

    @Size(max = 20, message = "El número de cuenta no debe exceder 20 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9]*$", message = "El número de cuenta solo permite caracteres alfanuméricos")
    private String numeroCuenta;

    private Boolean activo;

    @Builder.Default
    @Min(value = 0, message = "El número de página no puede ser menor a 0")
    private Integer pagina = 0;

    @Builder.Default
    @Min(value = 1, message = "El tamaño de página debe ser al menos 1")
    @Max(value = 100, message = "El tamaño de página no puede exceder 100")
    private Integer tamano = 10;
}

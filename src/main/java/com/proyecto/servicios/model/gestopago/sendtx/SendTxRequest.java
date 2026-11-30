package com.proyecto.servicios.model.gestopago.sendtx;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Solicitud de recarga o pago de servicio con cargo a cuenta bancaria del cliente")
public class SendTxRequest {

    @NotBlank(message = "El numero de cuenta es obligatorio")
    @Size(min = 10, max = 20, message = "El numero de cuenta debe tener entre 10 y 20 caracteres")
    @Pattern(regexp = "^[A-Za-z0-9]{10,20}$", message = "El numero de cuenta solo debe contener caracteres alfanumericos")
    @Schema(description = "Numero de cuenta activa del cliente desde la cual se descontara el monto", example = "1234567890")
    private String numeroCuenta;

    @NotNull(message = "El identificador del servicio (idServicio) es obligatorio")
    @Positive(message = "El idServicio debe ser un numero positivo")
    @Schema(description = "ID del servicio en el catalogo de GestoPago", example = "2284")
    private Integer idServicio;

    @NotNull(message = "El identificador del producto (idProducto) es obligatorio")
    @Positive(message = "El idProducto debe ser un numero positivo")
    @Schema(description = "ID del producto en el catalogo de GestoPago", example = "14302")
    private Integer idProducto;

    @NotNull(message = "El monto de pago es obligatorio")
    @DecimalMin(value = "1.00", message = "El monto minimo permitido es de 1.00")
    @Digits(integer = 10, fraction = 2, message = "El monto debe tener hasta 10 digitos enteros y maximo 2 decimales")
    @Schema(description = "Monto de la operacion en MXN", example = "100.00")
    private BigDecimal montoPago;

    @Pattern(regexp = "^#?\\d{10,15}$", message = "El telefono debe contener entre 10 y 15 digitos numericos (o prefijo # para pines)")
    @Schema(description = "Numero telefonico destino (10 digitos en recargas, 1111111111 en servicios tipoFront=2, #1111111111 en pines tipoServicio 10/11)", example = "5512345678")
    private String telefono;

    @Size(min = 1, max = 100, message = "La referencia debe tener entre 1 y 100 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9\\-_./]*$", message = "La referencia solo debe contener letras, numeros, guiones, puntos o diagonales")
    @Schema(description = "Referencia alfanumerica o codigo de barras del recibo/contrato (obligatoria en pagos de servicios tipoFront=2)", example = "987654321012")
    private String referencia;

    @Size(min = 8, max = 100, message = "La clave de idempotencia debe tener entre 8 y 100 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9_\\-]*$", message = "La clave de idempotencia solo permite letras, numeros, guiones y guion bajo")
    @Schema(description = "Clave unica opcional para prevenir cargos duplicados (tambien aceptada via header Idempotency-Key)", example = "recarga-20261030-0001")
    private String claveIdempotencia;

    @Pattern(regexp = "^\\d{4}$", message = "El PIN transaccional debe contener exactamente 4 digitos numericos")
    @Schema(description = "PIN transaccional de 4 digitos del cliente (requerido si el usuario tiene PIN configurado)", example = "1234")
    private String pinTransaccional;
}

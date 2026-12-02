package com.proyecto.servicios.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClienteRequest {

    // Datos Personales
    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 2, max = 50, message = "El nombre debe tener entre 2 y 50 caracteres")
    @Pattern(regexp = "^[\\p{L}]+(?:[ '\\-][\\p{L}]+)*$", message = "El nombre solo debe contener letras, espacios, guiones y apóstrofos")
    private String nombre;

    @Size(max = 50, message = "El segundo nombre debe tener máximo 50 caracteres")
    @Pattern(regexp = "^(?:[\\p{L}]+(?:[ '\\-][\\p{L}]+)*)?$", message = "El segundo nombre solo debe contener letras, espacios, guiones y apóstrofos")
    private String segundoNombre;

    @NotBlank(message = "El apellido paterno es obligatorio")
    @Size(min = 2, max = 50, message = "El apellido paterno debe tener entre 2 y 50 caracteres")
    @Pattern(regexp = "^[\\p{L}]+(?:[ '\\-][\\p{L}]+)*$", message = "El apellido paterno solo debe contener letras, espacios, guiones y apóstrofos")
    private String apellidoPaterno;

    @NotBlank(message = "El apellido materno es obligatorio")
    @Size(min = 2, max = 50, message = "El apellido materno debe tener entre 2 y 50 caracteres")
    @Pattern(regexp = "^[\\p{L}]+(?:[ '\\-][\\p{L}]+)*$", message = "El apellido materno solo debe contener letras, espacios, guiones y apóstrofos")
    private String apellidoMaterno;

    @NotNull(message = "La fecha de nacimiento es obligatoria")
    @Past(message = "La fecha de nacimiento no puede ser una fecha futura")
    private LocalDate fechaNacimiento;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 50, message = "La contraseña debe tener entre 8 y 50 caracteres")
    @Pattern(
        regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).+$",
        message = "La contraseña debe contener al menos una mayúscula, una minúscula, un número y un carácter especial"
    )
    private String password;

    @NotBlank(message = "La CURP es obligatoria")
    @Size(min = 18, max = 18, message = "La CURP debe contener 18 caracteres")
    @Pattern(regexp = "^[A-Z]{4}\\d{6}[HMX][A-Z]{5}[A-Z\\d]\\d$", message = "Formato de CURP inválido")
    private String curp;

    @NotBlank(message = "El RFC es obligatorio")
    @Size(min = 13, max = 13, message = "El RFC de persona física debe contener 13 caracteres")
    @Pattern(regexp = "^[A-ZÑ&]{4}\\d{6}[A-Z\\d]{3}$", message = "Formato de RFC inválido para persona física")
    private String rfc;

    @NotNull(message = "El sexo es obligatorio")
    private Character sexo;

    @NotNull(message = "El ID de la nacionalidad es obligatorio")
    @Positive(message = "El ID de la nacionalidad debe ser un número positivo")
    private Integer idNacionalidad;

    @Size(min = 3, max = 100, message = "La nacionalidad debe tener entre 3 y 100 caracteres")
    @Pattern(regexp = "^([a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]+)?$", message = "La nacionalidad solo debe contener letras y espacios")
    private String nacionalidad;

    @NotNull(message = "El ID del estado civil es obligatorio")
    @Positive(message = "El ID del estado civil debe ser un número positivo")
    private Integer idEstadoCivil;

    // Contacto
    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(message = "Debe tener un formato de correo electrónico válido")
    @Size(max = 100, message = "El correo electrónico debe tener máximo 100 caracteres")
    private String correoElectronico;

    @NotNull(message = "La lada móvil es obligatoria")
    @Min(value = 1, message = "La lada móvil debe tener al menos 1 dígito numérico")
    @Max(value = 999, message = "La lada móvil debe tener como máximo 3 dígitos numéricos")
    @Digits(integer = 3, fraction = 0, message = "La lada móvil debe ser un valor numérico de máximo 3 dígitos")
    private Integer ladaMovil;

    @NotBlank(message = "El teléfono móvil es obligatorio")
    @Size(min = 7, max = 10, message = "El teléfono móvil debe tener entre 7 y 10 dígitos")
    @Pattern(regexp = "^\\d{7,10}$", message = "El teléfono móvil debe contener entre 7 y 10 dígitos")
    private String telefonoMovil;

    @Min(value = 1, message = "La lada alternativa debe tener al menos 1 dígito numérico si se proporciona")
    @Max(value = 999, message = "La lada alternativa debe tener como máximo 3 dígitos numéricos si se proporciona")
    @Digits(integer = 3, fraction = 0, message = "La lada alternativa debe ser un valor numérico de máximo 3 dígitos")
    private Integer ladaAlternativo;

    @Pattern(regexp = "^(\\d{7,10})?$", message = "El teléfono alternativo debe contener entre 7 y 15 dígitos si se proporciona")
    private String telefonoAlternativo;

    // Información Laboral
    @NotNull(message = "El ID de la ocupación es obligatorio")
    @Positive(message = "El ID de la ocupación debe ser un número positivo")
    private Integer idOcupacion;

    @Size(max = 100, message = "La empresa debe tener máximo 100 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ.,&\\-\\s]*$", message = "La empresa contiene caracteres especiales no permitidos")
    private String empresa;

    @NotNull(message = "El ingreso mensual es obligatorio")
    @DecimalMin(value = "0.01", message = "El ingreso mensual debe ser mayor a cero")
    @DecimalMax(value = "9999999999.99", message = "El ingreso mensual excede el máximo permitido")
    @Digits(integer = 10, fraction = 2, message = "El ingreso mensual debe tener máximo 10 enteros y 2 decimales")
    private BigDecimal ingresoMensual;

    // Domicilio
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

    @AssertTrue(message = "El cliente debe ser mayor de edad (18 años o más)")
    @JsonIgnore
    public boolean esMayorDeEdad() {
        if (fechaNacimiento == null) {
            return true;
        }
        LocalDate hoy = LocalDate.now(ZoneId.systemDefault());
        return !fechaNacimiento.plusYears(18).isAfter(hoy)
                && !fechaNacimiento.plusYears(100).isBefore(hoy);
    }

    @AssertTrue(message = "El sexo debe ser 'H' (Hombre), 'M' (Mujer) o 'O' (Otro)")
    @JsonIgnore
    public boolean isSexoValido() {
        return sexo == null || sexo == 'H' || sexo == 'M' || sexo == 'O';
    }

    @AssertTrue(message = "El dígito verificador de la CURP no es válido")
    @JsonIgnore
    public boolean isCurpDigitoValido() {
        if (curp == null || !curp.matches("^[A-Z]{4}\\d{6}[HMX][A-Z]{5}[A-Z\\d]\\d$")) {
            return true;
        }
        String caracteres = "0123456789ABCDEFGHIJKLMNÑOPQRSTUVWXYZ";
        int suma = 0;
        for (int i = 0; i < 17; i++) {
            int indice = caracteres.indexOf(curp.charAt(i));
            if (indice < 0) {
                return false;
            }
            suma += indice * (18 - i);
        }
        return (10 - suma % 10) % 10 == Character.digit(curp.charAt(17), 10);
    }

    @AssertTrue(message = "La CURP no coincide con la fecha de nacimiento o el sexo")
    @JsonIgnore
    public boolean isCurpConsistenteConDatos() {
        if (curp == null || fechaNacimiento == null || sexo == null
                || !curp.matches("^[A-Z]{4}\\d{6}[HMX][A-Z]{5}[A-Z\\d]\\d$")) {
            return true;
        }
        int siglo = Character.isLetter(curp.charAt(16)) ? 2000 : 1900;
        LocalDate fechaCurp;
        try {
            fechaCurp = LocalDate.of(
                    siglo + Integer.parseInt(curp.substring(4, 6)),
                    Integer.parseInt(curp.substring(6, 8)),
                    Integer.parseInt(curp.substring(8, 10)));
        } catch (java.time.DateTimeException | NumberFormatException ex) {
            return false;
        }
        char sexoCurp = curp.charAt(10);
        boolean sexoCoincide = sexo == 'O' ? sexoCurp == 'X' : sexoCurp == sexo;
        return fechaNacimiento.equals(fechaCurp) && sexoCoincide;
    }

    @AssertTrue(message = "La lada y el teléfono móvil no corresponden a un formato permitido")
    @JsonIgnore
    public boolean isTelefonoMovilConsistente() {
        if (ladaMovil == null || telefonoMovil == null || telefonoMovil.isBlank()) {
            return true;
        }
        int longitud = telefonoMovil.length();
        boolean mexico = ladaMovil == 52 || ladaMovil == 521;
        if (mexico ? longitud != 10 : longitud < 7 || longitud > 15) {
            return false;
        }
        return !telefonoInvalidoPorPatron(telefonoMovil);
    }

    @AssertTrue(message = "Proporcione lada y teléfono alternativo juntos, y distintos del móvil")
    @JsonIgnore
    public boolean isTelefonoAlternativoConsistente() {
        boolean tieneLada = ladaAlternativo != null;
        boolean tieneTelefono = telefonoAlternativo != null && !telefonoAlternativo.isBlank();
        if (tieneLada != tieneTelefono) {
            return false;
        }
        if (!tieneLada) {
            return true;
        }
        boolean esMexico = ladaAlternativo == 52 || ladaAlternativo == 521;
        if (esMexico ? telefonoAlternativo.length() != 10
                : telefonoAlternativo.length() < 7 || telefonoAlternativo.length() > 15) {
            return false;
        }
        if (telefonoInvalidoPorPatron(telefonoAlternativo)) {
            return false;
        }
        return ladaMovil == null || telefonoMovil == null
                || !(ladaMovil.equals(ladaAlternativo) && telefonoMovil.equals(telefonoAlternativo));
    }

    @AssertTrue(message = "La contraseña no debe incluir el correo, nombre ni año de nacimiento")
    @JsonIgnore
    public boolean isPasswordIndependienteDeDatosPersonales() {
        if (password == null || password.isBlank()) {
            return true;
        }
        String passwordNormalizado = normalizarPassword(password);
        if (correoElectronico != null) {
            String correo = normalizarPassword(correoElectronico);
            int arroba = correo.indexOf('@');
            String usuarioCorreo = arroba > 0 ? correo.substring(0, arroba) : correo;
            if (passwordNormalizado.contains(correo) || usuarioCorreo.length() >= 3
                    && passwordNormalizado.contains(usuarioCorreo)) {
                return false;
            }
        }
        String nombreCompleto = ((nombre == null ? "" : nombre) + " "
                + (apellidoPaterno == null ? "" : apellidoPaterno) + " "
                + (apellidoMaterno == null ? "" : apellidoMaterno))
                .toLowerCase(Locale.ROOT);
        for (String parte : nombreCompleto.split("\\s+")) {
            if (parte.length() >= 3 && passwordNormalizado.contains(normalizarPassword(parte))) {
                return false;
            }
        }
        return fechaNacimiento == null
                || !passwordNormalizado.contains(Integer.toString(fechaNacimiento.getYear()));
    }

    @AssertTrue(message = "La contraseña es demasiado común")
    @JsonIgnore
    public boolean isPasswordNoComun() {
        if (password == null) {
            return true;
        }
        Set<String> comunes = Set.of("password123!", "password123", "admin123!", "qwerty123!",
                "abcd1234!", "welcome123!", "12345678aa!");
        return !comunes.contains(password.toLowerCase(Locale.ROOT));
    }

    private String normalizarPassword(String valor) {
        return Normalizer.normalize(valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    private boolean telefonoInvalidoPorPatron(String telefono) {
        if (telefono.chars().allMatch(c -> c == telefono.charAt(0))) {
            return true;
        }
        boolean ascendente = true;
        boolean descendente = true;
        for (int i = 1; i < telefono.length(); i++) {
            int diferencia = telefono.charAt(i) - telefono.charAt(i - 1);
            ascendente &= diferencia == 1;
            descendente &= diferencia == -1;
        }
        return ascendente || descendente
                || telefono.equals("1234567890")
                || telefono.equals("0987654321");
    }

    public void setCorreoElectronico(String correoElectronico) {
        this.correoElectronico = correoElectronico == null ? null : correoElectronico.trim().toLowerCase(Locale.ROOT);
    }

    public void setCurp(String curp) {
        this.curp = normalizarIdentificador(curp);
    }

    public void setRfc(String rfc) {
        this.rfc = normalizarIdentificador(rfc);
    }

    public void setTelefonoMovil(String telefonoMovil) {
        this.telefonoMovil = normalizarTelefono(telefonoMovil);
    }

    public void setTelefonoAlternativo(String telefonoAlternativo) {
        this.telefonoAlternativo = normalizarTelefono(telefonoAlternativo);
    }

    private String normalizarIdentificador(String valor) {
        return valor == null ? null : valor.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
    }

    private String normalizarTelefono(String valor) {
        return valor == null ? null : valor.replaceAll("\\s", "");
    }
}

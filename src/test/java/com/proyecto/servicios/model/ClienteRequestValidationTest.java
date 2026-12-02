package com.proyecto.servicios.model;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClienteRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    @DisplayName("Acepta registro con CURP verificada y normaliza identificadores")
    void registroValido_normalizaDatosUnicos() {
        ClienteRequest request = registroValido();
        request.setCorreoElectronico("  CARLOS@MAIL.COM ");
        request.setCurp(" helc 900510hmcrsn02 ");
        request.setRfc(" helc 900510ab1 ");

        assertTrue(validator.validate(request).isEmpty());
        assertEquals("carlos@mail.com", request.getCorreoElectronico());
        assertEquals("HELC900510HMCRSN02", request.getCurp());
        assertEquals("HELC900510AB1", request.getRfc());
    }

    @Test
    @DisplayName("Rechaza dígito verificador CURP incorrecto")
    void curpConDigitoIncorrecto_seRechaza() {
        ClienteRequest request = registroValido();
        request.setCurp("HELC900510HMCRSN01");

        assertTrue(propiedadesConError(request).contains("curpDigitoValido"));
    }

    @Test
    @DisplayName("Rechaza CURP que no coincide con fecha o sexo declarado")
    void curpNoCoincideConFecha_seRechaza() {
        ClienteRequest request = registroValido();
        request.setFechaNacimiento(LocalDate.of(1991, 5, 10));

        assertTrue(propiedadesConError(request).contains("curpConsistenteConDatos"));
    }

    @Test
    @DisplayName("Rechaza RFC de persona moral de 12 caracteres")
    void rfcDeDoceCaracteres_seRechaza() {
        ClienteRequest request = registroValido();
        request.setRfc("HELC900510AB");

        assertTrue(propiedadesConError(request).contains("rfc"));
    }

    @Test
    @DisplayName("Rechaza teléfono móvil secuencial y teléfono alternativo incompleto")
    void telefonosInvalidos_seRechazan() {
        ClienteRequest request = registroValido();
        request.setTelefonoMovil("1234567890");
        request.setLadaAlternativo(52);

        Set<String> errores = propiedadesConError(request);
        assertTrue(errores.contains("telefonoMovilConsistente"));
        assertTrue(errores.contains("telefonoAlternativoConsistente"));
    }

    private ClienteRequest registroValido() {
        ClienteRequest request = new ClienteRequest();
        request.setNombre("Carlos");
        request.setApellidoPaterno("Hernández");
        request.setApellidoMaterno("López");
        request.setFechaNacimiento(LocalDate.of(1990, 5, 10));
        request.setPassword("Segura123#");
        request.setCurp("HELC900510HMCRSN02");
        request.setRfc("HELC900510AB1");
        request.setSexo('H');
        request.setIdNacionalidad(1);
        request.setIdEstadoCivil(1);
        request.setCorreoElectronico("carlos@mail.com");
        request.setLadaMovil(52);
        request.setTelefonoMovil("2468135790");
        request.setIdOcupacion(1);
        request.setIngresoMensual(new BigDecimal("25000.00"));
        request.setCalle("Av. Reforma");
        request.setNumeroExterior("100");
        request.setColonia("Juárez");
        request.setMunicipio("Cuauhtémoc");
        request.setEstado("CDMX");
        request.setCodigoPostal("06600");
        request.setIdPais(1);
        return request;
    }

    private Set<String> propiedadesConError(ClienteRequest request) {
        Set<ConstraintViolation<ClienteRequest>> errores = validator.validate(request);
        assertFalse(errores.isEmpty(), "Se esperaban violaciones de validación");
        return errores.stream()
                .map(error -> error.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}

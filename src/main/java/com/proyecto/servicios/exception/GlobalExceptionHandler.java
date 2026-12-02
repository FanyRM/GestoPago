package com.proyecto.servicios.exception;

import com.proyecto.servicios.model.GenericResponse;
import com.proyecto.servicios.security.LogSanitizer;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> manejarValidaciones(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errores.put(campoRegistro(fieldError.getField()), fieldError.getDefaultMessage());
        }

        GenericResponse<Map<String, String>> respuesta = GenericResponse.error(
                HttpStatus.BAD_REQUEST.value(),
                "Error de validación en los campos de entrada",
                errores
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(respuesta);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> manejarConstraintViolation(ConstraintViolationException ex) {
        Map<String, String> errores = new HashMap<>();
        if (ex.getConstraintViolations() != null) {
            for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
                String path = violation.getPropertyPath() != null ? violation.getPropertyPath().toString() : "parametro";
                errores.put(campoRegistro(path), violation.getMessage());
            }
        }
        GenericResponse<Map<String, String>> respuesta = GenericResponse.error(
                HttpStatus.BAD_REQUEST.value(),
                "Error de validación en los parámetros de entrada",
                errores
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(respuesta);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> manejarTipoParametroInvalido(MethodArgumentTypeMismatchException ex) {
        String nombreParam = ex.getName() != null ? ex.getName() : "parametro";
        Class<?> reqType = ex.getRequiredType();
        String tipoEsperado = reqType != null ? reqType.getSimpleName() : "válido";
        Map<String, String> errores = new HashMap<>();
        errores.put(nombreParam, "El parámetro '" + nombreParam + "' tiene un tipo de dato o formato inválido (se esperaba " + tipoEsperado + ")");

        GenericResponse<Map<String, String>> respuesta = GenericResponse.error(
                HttpStatus.BAD_REQUEST.value(),
                "Tipo de dato inválido en los parámetros de la solicitud",
                errores
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(respuesta);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> manejarParametroFaltante(MissingServletRequestParameterException ex) {
        Map<String, String> errores = new HashMap<>();
        errores.put(ex.getParameterName(), "El parámetro '" + ex.getParameterName() + "' es obligatorio");

        GenericResponse<Map<String, String>> respuesta = GenericResponse.error(
                HttpStatus.BAD_REQUEST.value(),
                "Falta un parámetro obligatorio en la solicitud",
                errores
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(respuesta);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<GenericResponse<Void>> manejarMetodoNoSoportado(HttpRequestMethodNotSupportedException ex) {
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.METHOD_NOT_ALLOWED.value(),
                "Método HTTP no soportado para este endpoint: " + ex.getMethod()
        );
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(respuesta);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<GenericResponse<Void>> manejarMediaTypeNoSoportado(HttpMediaTypeNotSupportedException ex) {
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
                "Tipo de contenido (Content-Type) no soportado. Se requiere application/json"
        );
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(respuesta);
    }

    @ExceptionHandler(SaldoInsuficienteException.class)
    public ResponseEntity<GenericResponse<Void>> manejarSaldoInsuficiente(SaldoInsuficienteException ex) {
        log.warn("Operacion rechazada por fondos insuficientes: {}", LogSanitizer.sanitize(ex.getMessage()));
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.UNPROCESSABLE_ENTITY.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(respuesta);
    }

    @ExceptionHandler(OperacionRechazadaProveedorException.class)
    public ResponseEntity<GenericResponse<Void>> manejarRechazoProveedor(OperacionRechazadaProveedorException ex) {
        log.warn("Operacion rechazada por el proveedor externo: {}", LogSanitizer.sanitize(ex.getMessage()));
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.UNPROCESSABLE_ENTITY.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(respuesta);
    }

    @ExceptionHandler(TransaccionTimeoutConciliacionException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> manejarTimeoutConciliacion(TransaccionTimeoutConciliacionException ex) {
        log.warn("Transaccion en espera de conciliacion (upc={}): {}", ex.getUpc(), LogSanitizer.sanitize(ex.getMessage()));
        Map<String, String> datos = new HashMap<>();
        datos.put("upc", ex.getUpc());
        datos.put("estatus", "PENDIENTE_CONCILIACION");

        GenericResponse<Map<String, String>> respuesta = GenericResponse.error(
                HttpStatus.GATEWAY_TIMEOUT.value(),
                ex.getMessage(),
                datos
        );
        return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT).body(respuesta);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<GenericResponse<Void>> manejarDuplicadoRecurso(DuplicateResourceException ex) {
        log.warn("Conflicto por duplicidad: {}", LogSanitizer.sanitize(ex.getMessage()));
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.CONFLICT.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(respuesta);
    }

    @ExceptionHandler(RegistroDuplicadoException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> manejarDuplicadoDeRegistro(RegistroDuplicadoException ex) {
        GenericResponse<Map<String, String>> respuesta = GenericResponse.error(
                HttpStatus.CONFLICT.value(),
                ex.getMessage(),
                ex.getErrores()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(respuesta);
    }

    @ExceptionHandler(RegistroValidacionException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> manejarValidacionDeRegistro(RegistroValidacionException ex) {
        GenericResponse<Map<String, String>> respuesta = GenericResponse.error(
                HttpStatus.BAD_REQUEST.value(),
                ex.getMessage(),
                ex.getErrores()
        );
        return ResponseEntity.badRequest().body(respuesta);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<GenericResponse<Object>> manejarConflictoDeIntegridad(DataIntegrityViolationException ex) {
        log.warn("Conflicto de unicidad o integridad al persistir el recurso.");
        String detalle = ex.getMostSpecificCause() != null
                ? ex.getMostSpecificCause().getMessage()
                : null;
        Map<String, String> errores = erroresDeConstraint(detalle);
        GenericResponse<Object> respuesta = errores.isEmpty()
                ? GenericResponse.error(HttpStatus.CONFLICT.value(),
                        "El registro entra en conflicto con información existente.")
                : GenericResponse.error(HttpStatus.CONFLICT.value(),
                        "No fue posible registrar con la información proporcionada.", errores);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(respuesta);
    }

    private Map<String, String> erroresDeConstraint(String detalle) {
        if (detalle == null) {
            return Map.of();
        }

        String constraint = detalle.toLowerCase(Locale.ROOT);
        if (constraint.contains("curp")) {
            return Map.of("curp", "La CURP ya está asociada a un registro.");
        }
        if (constraint.contains("rfc")) {
            return Map.of("rfc", "El RFC ya está asociado a un registro.");
        }
        if (constraint.contains("correo")) {
            return Map.of("correoElectronico", "El correo ya está asociado a un registro.");
        }
        if (constraint.contains("telefono_movil")) {
            return Map.of("telefonoMovil", "El teléfono móvil ya está asociado a un registro.");
        }
        return Map.of();
    }

    private String campoRegistro(String campo) {
        return switch (campo) {
            case "esMayorDeEdad" -> "fechaNacimiento";
            case "sexoValido" -> "sexo";
            case "curpDigitoValido", "curpConsistenteConDatos" -> "curp";
            case "telefonoMovilConsistente" -> "telefonoMovil";
            case "telefonoAlternativoConsistente" -> "telefonoAlternativo";
            case "passwordIndependienteDeDatosPersonales", "passwordNoComun" -> "password";
            default -> campo;
        };
    }

    @ExceptionHandler(CuentaNoOperativaException.class)
    public ResponseEntity<GenericResponse<Void>> manejarCuentaNoOperativa(CuentaNoOperativaException ex) {
        log.warn("Cuenta no operativa: {}", LogSanitizer.sanitize(ex.getMessage()));
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.BAD_REQUEST.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(respuesta);
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<GenericResponse<Void>> manejarReglaNegocio(ReglaNegocioException ex) {
        log.warn("Violacion de regla de negocio: {}", LogSanitizer.sanitize(ex.getMessage()));
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.BAD_REQUEST.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(respuesta);
    }

    @ExceptionHandler(ProveedorExternoException.class)
    public ResponseEntity<GenericResponse<Void>> manejarProveedorExterno(ProveedorExternoException ex) {
        log.error("Fallo del servicio externo: {}", LogSanitizer.sanitize(ex.getMessage()));
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.BAD_GATEWAY.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(respuesta);
    }

    @ExceptionHandler({ResourceNotFoundException.class, CatalogoNotFoundException.class,
            ClienteNoEncontradoException.class, UsuarioNoEncontradoException.class, UsuarioNotFoundException.class})
    public ResponseEntity<GenericResponse<Void>> manejarNoEncontrado(RuntimeException ex) {
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.NOT_FOUND.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(respuesta);
    }

    @ExceptionHandler({CurpDuplicadaException.class, RfcDuplicadoException.class, CorreoDuplicadoException.class})
    public ResponseEntity<GenericResponse<Void>> manejarDuplicados(ClienteNegocioException ex) {
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.CONFLICT.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(respuesta);
    }

    @ExceptionHandler(ClienteNegocioException.class)
    public ResponseEntity<GenericResponse<Void>> manejarClienteNegocio(ClienteNegocioException ex) {
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.BAD_REQUEST.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(respuesta);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<GenericResponse<Void>> manejarCuerpoIlegible(HttpMessageNotReadableException ex) {
        log.warn("Cuerpo de solicitud invalido o no legible");
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.BAD_REQUEST.value(),
                "El cuerpo de la solicitud no tiene un formato JSON valido o contiene datos ilegibles"
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(respuesta);
    }

    @ExceptionHandler(CatalogoException.class)
    public ResponseEntity<GenericResponse<Void>> manejarCatalogoException(CatalogoException ex) {
        HttpStatus status = ex.getResponseEnum() != null ? ex.getResponseEnum().getHttpStatus() : HttpStatus.INTERNAL_SERVER_ERROR;
        String mensaje = ex.getMessage() != null ? ex.getMessage() : "Error en el catalogo";
        GenericResponse<Void> respuesta = GenericResponse.error(status.value(), mensaje);
        return ResponseEntity.status(status).body(respuesta);
    }

    @ExceptionHandler(CuentaBloqueadaException.class)
    public ResponseEntity<GenericResponse<Void>> handleCuentaBloqueada(CuentaBloqueadaException ex) {
        log.warn("Cuenta bloqueada: {}", LogSanitizer.sanitize(ex.getMessage()));
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.LOCKED.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.LOCKED).body(respuesta);
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<GenericResponse<Void>> handleRateLimitExceeded(RateLimitExceededException ex) {
        log.warn("Limite de intentos excedido; retryAfterSeconds={}: {}", ex.getRetryAfterSeconds(), LogSanitizer.sanitize(ex.getMessage()));
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.TOO_MANY_REQUESTS.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()))
                .body(respuesta);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<GenericResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        log.warn("Fallo de credenciales: {}", LogSanitizer.sanitize(ex.getMessage()));
        GenericResponse<Void> response = GenericResponse.error(
                HttpStatus.UNAUTHORIZED.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<GenericResponse<Void>> handleDisabled(DisabledException ex) {
        log.warn("Cuenta deshabilitada o inactiva: {}", LogSanitizer.sanitize(ex.getMessage()));
        GenericResponse<Void> response = GenericResponse.error(
                HttpStatus.FORBIDDEN.value(),
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<GenericResponse<Void>> manejarAccesoDenegado(AccessDeniedException ex) {
        log.warn("Acceso denegado a recurso protegido: {}", LogSanitizer.sanitize(ex.getMessage()));
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.FORBIDDEN.value(),
                "Acceso denegado: No cuenta con autorizacion para ejecutar esta operacion"
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(respuesta);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<GenericResponse<Void>> manejarAutenticacion(AuthenticationException ex) {
        log.warn("Fallo de autenticacion en solicitud entrante: {}", LogSanitizer.sanitize(ex.getMessage()));
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.UNAUTHORIZED.value(),
                "Autenticacion requerida o token invalido"
        );
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(respuesta);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<GenericResponse<Void>> manejarExcepcionGenerica(Exception ex) {
        log.error("Error no controlado en el servidor: ", ex);
        GenericResponse<Void> respuesta = GenericResponse.error(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Ha ocurrido un error inesperado al procesar la solicitud en el servidor. Por favor comuniquese con el administrador."
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(respuesta);
    }

}

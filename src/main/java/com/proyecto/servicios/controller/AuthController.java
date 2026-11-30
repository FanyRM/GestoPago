package com.proyecto.servicios.controller;

import com.proyecto.servicios.exception.ReglaNegocioException;
import com.proyecto.servicios.model.GenericResponse;
import com.proyecto.servicios.model.PageResponse;
import com.proyecto.servicios.model.seguridad.AdminReset2faRequest;
import com.proyecto.servicios.model.seguridad.AuditoriaLoginResponse;
import com.proyecto.servicios.model.seguridad.AuthResponse;
import com.proyecto.servicios.model.seguridad.ChallengeTokenRequest;
import com.proyecto.servicios.model.seguridad.ClientMetadata;
import com.proyecto.servicios.model.seguridad.LoginRequest;
import com.proyecto.servicios.model.seguridad.PinCambioRequest;
import com.proyecto.servicios.model.seguridad.PinConfiguracionRequest;
import com.proyecto.servicios.model.seguridad.RefreshTokenRequest;
import com.proyecto.servicios.model.seguridad.TotpVerificationRequest;
import com.proyecto.servicios.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@Tag(
        name = "Autenticación & Seguridad",
        description = "Endpoints para inicio de sesión, verificación MFA TOTP, refresh tokens, cierre de sesión y auditoría"
)
public class AuthController {

    private static final String HEADER_X_FORWARDED_FOR = "X-Forwarded-For";
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_IP_LENGTH = 64;

    private final AuthService authService;

    @Value("${app.auth.trust-forwarded-headers:true}")
    private boolean trustForwardedHeaders = true;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping(value = "/login", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Inicio de sesión",
            description = "Autentica al usuario mediante correo y contrasena, iniciando desafio MFA TOTP o emitiendo tokens si procede"
    )
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(authService.login(request, extraerMetadata(httpRequest)));
    }

    @PostMapping(value = "/totp/verificar", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Verificar código TOTP",
            description = "Completa el enrolamiento o verificación MFA TOTP usando challengeToken y código de 6 dígitos"
    )
    public ResponseEntity<AuthResponse> verificarTotp(
            @Valid @RequestBody TotpVerificationRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(authService.verificarTotp(request, extraerMetadata(httpRequest)));
    }

    @PostMapping(value = "/refresh", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Renovar Access Token",
            description = "Rota un refresh token válido y emite un nuevo Access Token JWT junto con un nuevo refresh token"
    )
    public ResponseEntity<AuthResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(authService.refresh(request, extraerMetadata(httpRequest)));
    }

    @PostMapping(value = "/logout", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Cerrar sesión actual",
            description = "Revoca el refresh token enviado y/o invalida el Access Token Bearer mediante token_version"
    )
    public ResponseEntity<GenericResponse<Void>> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader,
            @RequestBody(required = false) @Valid RefreshTokenRequest request,
            HttpServletRequest httpRequest) {
        authService.logout(authorizationHeader, request, extraerMetadata(httpRequest));
        return ResponseEntity.ok(respuestaExitosa("Sesion cerrada exitosamente"));
    }

    @PostMapping(value = "/logout-all", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("isAuthenticated()")
    @SecurityRequirement(name = "BearerAuth")
    @Operation(
            summary = "Cerrar todas las sesiones",
            description = "Revoca todos los refresh tokens activos del usuario autenticado e incrementa su token_version"
    )
    public ResponseEntity<GenericResponse<Void>> logoutAll(HttpServletRequest httpRequest) {
        authService.logoutAll(extraerMetadata(httpRequest));
        return ResponseEntity.ok(respuestaExitosa("Todas las sesiones fueron cerradas exitosamente"));
    }

    @GetMapping(value = "/auditoria", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "BearerAuth")
    @Operation(
            summary = "Consultar auditoría de login (Solo ADMIN)",
            description = "Retorna el registro paginado de eventos de autenticación filtrado opcionalmente por correo"
    )
    public ResponseEntity<PageResponse<AuditoriaLoginResponse>> consultarAuditoria(
            @RequestParam(value = "correo", required = false) String correo,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        if (page < 0) {
            throw new ReglaNegocioException("El numero de pagina no puede ser negativo.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ReglaNegocioException("El tamano de pagina debe estar entre 1 y " + MAX_PAGE_SIZE + ".");
        }
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(authService.consultarAuditoria(correo, pageable));
    }

    @PostMapping(
            value = {"/totp/enviar-correo", "/2fa/reenviar-otp"},
            produces = MediaType.APPLICATION_JSON_VALUE,
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Enviar código OTP 2FA por correo electrónico",
            description = "Envía un código OTP alternativo de 6 dígitos al correo del usuario para completar un desafío MFA vigente"
    )
    public ResponseEntity<GenericResponse<Map<String, Object>>> enviarOtpCorreo(
            @Valid @RequestBody ChallengeTokenRequest request,
            HttpServletRequest httpRequest) {
        Map<String, Object> resultado = authService.enviarOtpCorreo(
                request.getChallengeToken(), extraerMetadata(httpRequest));
        return ResponseEntity.ok(GenericResponse.exito(resultado, String.valueOf(resultado.get("mensaje"))));
    }

    @PostMapping(
            value = "/admin/reset-2fa",
            produces = MediaType.APPLICATION_JSON_VALUE,
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "BearerAuth")
    @Operation(
            summary = "Restablecer dispositivo 2FA TOTP de un usuario (Solo ADMIN)",
            description = "Autoriza la re-vinculación de Google Authenticator cuando un usuario cambió o extravió su dispositivo"
    )
    public ResponseEntity<GenericResponse<Void>> resetear2faPorAdmin(
            @Valid @RequestBody AdminReset2faRequest request,
            HttpServletRequest httpRequest) {
        authService.resetear2faPorAdmin(request.getCorreo(), extraerMetadata(httpRequest));
        return ResponseEntity.ok(respuestaExitosa(
                "Token 2FA restablecido. El usuario debera vincular su nuevo dispositivo en el proximo acceso."));
    }

    @PostMapping(
            value = "/pin",
            produces = MediaType.APPLICATION_JSON_VALUE,
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("isAuthenticated()")
    @SecurityRequirement(name = "BearerAuth")
    @Operation(
            summary = "Configurar PIN transaccional de 4 dígitos",
            description = "Configura o actualiza el NIP/PIN transaccional de 4 dígitos del usuario autenticado"
    )
    public ResponseEntity<GenericResponse<Void>> configurarPin(
            @Valid @RequestBody PinConfiguracionRequest request,
            HttpServletRequest httpRequest) {
        authService.configurarPinTransaccional(request, extraerMetadata(httpRequest));
        return ResponseEntity.ok(respuestaExitosa("PIN transaccional configurado exitosamente"));
    }

    @PostMapping(
            value = "/pin/cambiar-con-seguridad",
            produces = MediaType.APPLICATION_JSON_VALUE,
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("isAuthenticated()")
    @SecurityRequirement(name = "BearerAuth")
    @Operation(
            summary = "Cambiar PIN transaccional con contraseña y código 2FA",
            description = "Actualiza el PIN transaccional de 4 dígitos verificando contraseña de acceso y código TOTP de 6 dígitos"
    )
    public ResponseEntity<GenericResponse<Void>> cambiarPinConSeguridad(
            @Valid @RequestBody PinCambioRequest request,
            HttpServletRequest httpRequest) {
        authService.cambiarPinConSeguridad(request, extraerMetadata(httpRequest));
        return ResponseEntity.ok(respuestaExitosa("PIN transaccional actualizado exitosamente"));
    }

    @GetMapping(value = "/verificar-sesion", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("isAuthenticated()")
    @SecurityRequirement(name = "BearerAuth")
    @Operation(
            summary = "Verificar estado de la sesión actual",
            description = "Retorna el estado de la sesión autenticada, si tiene 2FA activo y si cuenta con PIN transaccional configurado"
    )
    public ResponseEntity<GenericResponse<Map<String, Object>>> verificarSesion() {
        Map<String, Object> sesion = authService.verificarSesionActual();
        return ResponseEntity.ok(GenericResponse.exito(sesion, "Sesion activa y valida"));
    }

    private GenericResponse<Void> respuestaExitosa(String mensaje) {
        GenericResponse<Void> response = new GenericResponse<>();
        response.setCodigo(0);
        response.setMensaje(mensaje);
        return response;
    }

    private ClientMetadata extraerMetadata(HttpServletRequest request) {
        if (request == null) {
            return ClientMetadata.desconocido();
        }
        String ip = resolverIpOrigen(request);
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
        return ClientMetadata.of(ip, userAgent);
    }

    private String resolverIpOrigen(HttpServletRequest request) {
        String ipCandidata = null;
        if (trustForwardedHeaders) {
            String forwardedFor = request.getHeader(HEADER_X_FORWARDED_FOR);
            if (forwardedFor != null && !forwardedFor.isBlank()) {
                int commaIndex = forwardedFor.indexOf(',');
                String primerIp = commaIndex >= 0 ? forwardedFor.substring(0, commaIndex) : forwardedFor;
                if (!primerIp.isBlank()) {
                    ipCandidata = primerIp;
                }
            }
        }
        if (ipCandidata == null || ipCandidata.isBlank()) {
            ipCandidata = request.getRemoteAddr();
        }
        return sanitizarIp(ipCandidata);
    }

    private static String sanitizarIp(String ip) {
        if (ip == null) {
            return null;
        }
        String limpia = ip.replace("\r", "").replace("\n", "").trim();
        if (limpia.isEmpty()) {
            return null;
        }
        return limpia.length() > MAX_IP_LENGTH ? limpia.substring(0, MAX_IP_LENGTH) : limpia;
    }
}

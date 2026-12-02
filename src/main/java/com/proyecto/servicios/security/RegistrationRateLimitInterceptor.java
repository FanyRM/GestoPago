package com.proyecto.servicios.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
@ConditionalOnBean(LoginRateLimiter.class)
public class RegistrationRateLimitInterceptor implements HandlerInterceptor {

    private final LoginRateLimiter rateLimiter;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("POST".equalsIgnoreCase(request.getMethod())
                && ("/clientes".equals(request.getServletPath())
                || "/clientes/verificar-disponibilidad".equals(request.getServletPath()))) {
            rateLimiter.verificarYRegistrarSolicitudRegistro(request.getRemoteAddr());
        }
        return true;
    }
}

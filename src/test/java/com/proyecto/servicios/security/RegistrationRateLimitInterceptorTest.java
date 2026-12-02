package com.proyecto.servicios.security;

import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RegistrationRateLimitInterceptorTest {

    @Mock
    private LoginRateLimiter rateLimiter;

    @InjectMocks
    private RegistrationRateLimitInterceptor interceptor;

    @Test
    void postRegistroAplicaRateLimitAntesDeResolverArgumentos() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/clientes");
        request.setServletPath("/clientes");
        request.setRemoteAddr("192.0.2.10");
        HttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
        verify(rateLimiter).verificarYRegistrarSolicitudRegistro("192.0.2.10");
    }

    @Test
    void otrasRutasNoConsumenLimiteDeRegistro() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.setServletPath("/auth/login");

        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
        verify(rateLimiter, never()).verificarYRegistrarSolicitudRegistro(org.mockito.ArgumentMatchers.any());
    }
}

package com.proyecto.servicios.config;

import com.proyecto.servicios.security.RegistrationRateLimitInterceptor;
import com.proyecto.servicios.security.LoginRateLimiter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
@ConditionalOnBean(LoginRateLimiter.class)
public class RegistrationRateLimitConfiguration implements WebMvcConfigurer {

    private final RegistrationRateLimitInterceptor registrationRateLimitInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(registrationRateLimitInterceptor)
                .addPathPatterns("/clientes", "/clientes/verificar-disponibilidad");
    }
}

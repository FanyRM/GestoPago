package com.proyecto.servicios.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class GestoPagoScheduler {

    private final CatalogoProductoService catalocoProductoService;

    @Value("${gestopago.catalogo.preload-on-startup:true}")
    private boolean preloadOnStartup = true;

    @EventListener(ApplicationReadyEvent.class)
    public void precargarCatalogoAlIniciar() {
        if (!preloadOnStartup) {
            return;
        }
        CompletableFuture.runAsync(() -> {
            try {
                catalocoProductoService.precargarCatalogoSiVacio();
            } catch (Exception e) {
                log.warn("Error durante la precarga inicial del catalogo GestoPago: {}", e.getMessage());
            }
        });
    }

    @Scheduled(cron = "0 0 6 * * *", zone = "America/Mexico_City")
    public void sincronizarCatalogoDiario() {
        try {
            log.info("Iniciando sincronizacion programada diaria del catalogo GestoPago");
            catalocoProductoService.sincronizarCatalogo();
        } catch (Exception e) {
            log.error("Error en sincronizacion programada diaria del catalogo GestoPago: {}", e.getMessage());
        }
    }
}

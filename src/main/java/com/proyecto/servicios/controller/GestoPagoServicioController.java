package com.proyecto.servicios.controller;

import com.proyecto.servicios.model.GenericResponse;
import com.proyecto.servicios.model.gestopago.catalogo.ServicioReferenciaResponse;
import com.proyecto.servicios.service.CatalogoProductoService;
import com.proyecto.servicios.util.LogoServicioResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

@RestController
@RequestMapping("/gestopago")
@Tag(
        name = "Recursos & Metadatos de Servicios GestoPago",
        description = "Endpoints públicos para consulta de logotipos oficiales (proxy anti-CORS) y reglas de referencia por servicio"
)
public class GestoPagoServicioController {

    private static final String CACHE_HEADER_24H = "public, max-age=86400";

    private final CatalogoProductoService catalogoProductoService;
    private final RestTemplate restTemplate;

    @Autowired
    public GestoPagoServicioController(CatalogoProductoService catalogoProductoService) {
        this(catalogoProductoService, new RestTemplate());
    }

    public GestoPagoServicioController(CatalogoProductoService catalogoProductoService, RestTemplate restTemplate) {
        this.catalogoProductoService = catalogoProductoService;
        this.restTemplate = restTemplate;
    }

    @GetMapping(
            value = {"/servicios/{idServicio}/logo", "/logo/{idServicio}"},
            produces = MediaType.IMAGE_PNG_VALUE
    )
    @Operation(
            summary = "Obtener logotipo oficial del servicio (Proxy PNG)",
            description = "Sirve el logotipo oficial desde el CDN de GestoPago con cabeceras de caché y evita bloqueos CORS en clientes web"
    )
    public ResponseEntity<byte[]> obtenerLogoServicio(@PathVariable("idServicio") String idServicio) {
        String urlPrimaria = LogoServicioResolver.resolverUrlCdnOficial(idServicio);
        byte[] imagen = descargarImagen(urlPrimaria);

        if (imagen == null || imagen.length == 0) {
            imagen = descargarImagen(LogoServicioResolver.resolverUrlCdnDefault());
        }

        if (imagen != null && imagen.length > 0) {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.IMAGE_PNG);
            headers.setCacheControl(CACHE_HEADER_24H);
            return new ResponseEntity<>(imagen, headers, HttpStatus.OK);
        }

        return ResponseEntity.notFound().build();
    }

    @GetMapping(
            value = "/servicios/{idServicio}/referencia",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Consultar reglas de referencia y productos por servicio",
            description = "Retorna si el servicio requiere referencia o teléfono, dígito verificador, leyenda de ayuda, logo y productos asociados"
    )
    public ResponseEntity<GenericResponse<ServicioReferenciaResponse>> obtenerReferenciaServicio(
            @PathVariable("idServicio") Integer idServicio) {
        ServicioReferenciaResponse info = catalogoProductoService.obtenerInfoReferenciaServicio(idServicio);
        return ResponseEntity.ok(GenericResponse.exito(info, "Información de servicio obtenida exitosamente"));
    }

    private byte[] descargarImagen(String url) {
        try {
            return restTemplate.getForObject(url, byte[].class);
        } catch (Exception ignored) {
            return null;
        }
    }
}

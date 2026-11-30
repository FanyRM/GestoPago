package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.client.GestoPagoCatProduct;
import com.proyecto.servicios.enums.ApiResponseEnum;
import com.proyecto.servicios.exception.CatalogoException;
import com.proyecto.servicios.exception.CatalogoNotFoundException;
import com.proyecto.servicios.exception.ReglaNegocioException;
import com.proyecto.servicios.exception.ResourceNotFoundException;
import com.proyecto.servicios.model.gestopago.catalogo.CatalogoCacheDto;
import com.proyecto.servicios.model.gestopago.catalogo.CatalogoProductoResponse;
import com.proyecto.servicios.model.gestopago.catalogo.GestoPagoCatProductResponse;
import com.proyecto.servicios.model.gestopago.catalogo.ProductoXml;
import com.proyecto.servicios.model.gestopago.catalogo.ServicioReferenciaResponse;
import com.proyecto.servicios.repositorys.mongo.CatalogoProductoRepository;
import com.proyecto.servicios.service.CatalogoProductoService;
import com.proyecto.servicios.service.GestoPagoTokenService;
import com.proyecto.servicios.util.LogoServicioResolver;
import feign.FeignException;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.StringReader;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class CatalogoProductoServiceImpl implements CatalogoProductoService {

    private static final int MAX_REINTENTOS = 3;
    private static final long ESPERA_ENTRE_REINTENTOS_MS = 2000L;
    private static final JAXBContext JAXB_CONTEXT = crearJaxbContext();

    private final GestoPagoCatProduct catProductClient;
    private final CatalogoProductoRepository catalogoRepository;
    private final GestoPagoTokenService gestoPagoTokenService;

    private volatile CatalogoCacheDto memoriaCache;

    @Value("${gestopago.auth.id-distribuidor:83}")
    private Integer idDistribuidor;

    @Value("${gestopago.auth.codigo-dispositivo:GPS83-TPV-17}")
    private String codigoDispositivo;

    @Override
    public void sincronizarCatalogo() {
        String token = obtenerBearerToken();
        if (token == null) {
            log.warn("No se pudo obtener el token para sincronizar el catalogo");
            return;
        }

        String xmlRespuesta = invocarServicioConReintentos(token);

        if (xmlRespuesta == null) {
            log.warn("No se obtuvo respuesta XML del catalogo");
            return;
        }

        List<ProductoXml> productos = deserializarXml(xmlRespuesta);

        if (productos == null || productos.isEmpty()) {
            log.warn("El catálogo deserializado está vacío");
            return;
        }

        CatalogoCacheDto nuevoCache = new CatalogoCacheDto();
        nuevoCache.setProductos(productos);
        nuevoCache.setFechaActualizacion(LocalDateTime.now(ZoneId.systemDefault()));
        nuevoCache.setTotalProductos(productos.size());
        this.memoriaCache = nuevoCache;

        almacenarEnMongo(productos);
    }

    private CatalogoCacheDto obtenerCacheConRespaldo() {
        try {
            CatalogoCacheDto mongoCache = catalogoRepository.findTopByOrderByFechaActualizacionDesc().orElse(null);
            if (mongoCache != null && mongoCache.getProductos() != null && !mongoCache.getProductos().isEmpty()) {
                this.memoriaCache = mongoCache;
                return mongoCache;
            }
        } catch (Exception e) {
            log.warn("MongoDB no disponible temporalmente, usando cache en memoria / sincronizacion directa: {}", e.getMessage());
        }

        if (this.memoriaCache == null || this.memoriaCache.getProductos() == null || this.memoriaCache.getProductos().isEmpty()) {
            try {
                sincronizarCatalogo();
            } catch (Exception ex) {
                log.warn("No fue posible sincronizar catalogo directo desde GestoPago: {}", ex.getMessage());
            }
        }
        return this.memoriaCache;
    }

    @Override
    public void precargarCatalogoSiVacio() {
        try {
            CatalogoCacheDto cache = obtenerCacheConRespaldo();
            if (cache == null || cache.getProductos() == null || cache.getProductos().isEmpty()) {
                log.info("Catalogo vacio al iniciar; ejecutando precarga automatica");
                sincronizarCatalogo();
                cache = this.memoriaCache;
            }
            if (cache == null || cache.getProductos() == null || cache.getProductos().isEmpty()) {
                cargarRespaldoLocalJson();
            }
        } catch (Exception e) {
            log.warn("No fue posible verificar/precargar el catalogo inicial: {}", e.getMessage());
        }
    }

    private void cargarRespaldoLocalJson() {
        try (java.io.InputStream is = getClass().getClassLoader()
                .getResourceAsStream("catalogo_productos_respaldo.json")) {
            if (is == null) {
                return;
            }
            String rawJson = new String(is.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            com.google.gson.Gson gson = new com.google.gson.Gson();
            java.lang.reflect.Type listType =
                    new com.google.gson.reflect.TypeToken<List<ProductoXml>>() {}.getType();
            List<ProductoXml> productos = gson.fromJson(rawJson, listType);
            if (productos != null && !productos.isEmpty()) {
                enriquecerLogos(productos);
                CatalogoCacheDto nuevoCache = new CatalogoCacheDto();
                nuevoCache.setProductos(productos);
                nuevoCache.setFechaActualizacion(LocalDateTime.now(ZoneId.systemDefault()));
                nuevoCache.setTotalProductos(productos.size());
                this.memoriaCache = nuevoCache;
                almacenarEnMongo(productos);
                log.info("Catalogo cargado desde respaldo local JSON ({} productos)", productos.size());
            }
        } catch (Exception e) {
            log.warn("No fue posible cargar el respaldo local JSON del catalogo: {}", e.getMessage());
        }
    }

    @Override
    public CatalogoProductoResponse obtenerCatalogo() {
        CatalogoCacheDto cache = obtenerCacheConRespaldo();
        if (cache == null || cache.getProductos() == null || cache.getProductos().isEmpty()) {
            throw new CatalogoException(ApiResponseEnum.MONGO_NOT_FOUND);
        }

        enriquecerLogos(cache.getProductos());

        return CatalogoProductoResponse.builder()
                .codigo(ApiResponseEnum.OK.getCodigo())
                .mensaje(ApiResponseEnum.OK.getMensaje())
                .totalProductos(cache.getTotalProductos())
                .fechaActualizacion(cache.getFechaActualizacion())
                .productos(cache.getProductos())
                .build();
    }

    @Override
    public ProductoXml validarYObtenerProducto(Integer idServicio, Integer idProducto) {
        if (idServicio == null || idProducto == null) {
            throw new ReglaNegocioException("El idServicio y el idProducto son obligatorios.");
        }

        CatalogoCacheDto cache = obtenerCacheConRespaldo();

        if (cache == null || cache.getProductos() == null || cache.getProductos().isEmpty()) {
            throw new CatalogoNotFoundException(
                    "El catalogo de servicios no se encuentra cargado o disponible en este momento.");
        }

        String idServicioStr = String.valueOf(idServicio).trim();
        String idProductoStr = String.valueOf(idProducto).trim();

        boolean servicioExiste = cache.getProductos().stream()
                .anyMatch(p -> idServicioStr.equalsIgnoreCase(p.getIdServicio()));

        if (!servicioExiste) {
            throw new ReglaNegocioException(
                    "El servicio solicitado (" + idServicio + ") no existe en el catalogo autorizado.");
        }

        return cache.getProductos().stream()
                .filter(p -> idServicioStr.equalsIgnoreCase(p.getIdServicio())
                        && idProductoStr.equalsIgnoreCase(p.getIdProducto()))
                .findFirst()
                .orElseThrow(() -> new ReglaNegocioException(
                        "El producto solicitado (" + idProducto + ") no existe o no pertenece al servicio " + idServicio + "."));
    }

    @Override
    public ServicioReferenciaResponse obtenerInfoReferenciaServicio(Integer idServicio) {
        if (idServicio == null || idServicio <= 0) {
            throw new ReglaNegocioException("El identificador del servicio (idServicio) debe ser un numero positivo.");
        }

        CatalogoCacheDto cache = obtenerCacheConRespaldo();

        if (cache == null || cache.getProductos() == null || cache.getProductos().isEmpty()) {
            throw new CatalogoNotFoundException("El catalogo de servicios no se encuentra cargado o disponible.");
        }

        String idServicioStr = String.valueOf(idServicio).trim();
        List<ProductoXml> productosServicio = cache.getProductos().stream()
                .filter(p -> idServicioStr.equalsIgnoreCase(p.getIdServicio()))
                .toList();

        if (productosServicio.isEmpty()) {
            throw new ResourceNotFoundException("El servicio con ID " + idServicio + " no existe en el catalogo.");
        }

        enriquecerLogos(productosServicio);
        ProductoXml muestra = productosServicio.get(0);
        boolean esPagoConReferencia = "2".equals(muestra.getTipoFront());
        boolean esPinEntretenimientoOPrepago = "10".equals(muestra.getIdCatTipoServicio())
                || "11".equals(muestra.getIdCatTipoServicio());
        boolean tieneDv = "1".equals(muestra.getHasDigitoVerificador())
                || "true".equalsIgnoreCase(muestra.getHasDigitoVerificador());
        String telefonoDefecto = esPinEntretenimientoOPrepago
                ? "#1111111111"
                : (esPagoConReferencia ? "1111111111" : null);
        java.math.BigDecimal comision = null;
        if (esPagoConReferencia && muestra.getPrecio() != null && !muestra.getPrecio().isBlank()) {
            try {
                comision = new java.math.BigDecimal(muestra.getPrecio().trim());
            } catch (NumberFormatException ignored) {
                comision = java.math.BigDecimal.ZERO;
            }
        }
        String leyenda = productosServicio.stream()
                .map(ProductoXml::getLegend)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .findFirst()
                .orElse(esPagoConReferencia
                        ? "Capture la referencia exacta que aparece en su recibo o estado de cuenta."
                        : "Capture el numero telefonico de 10 digitos sin espacios.");

        return ServicioReferenciaResponse.builder()
                .idServicio(idServicio)
                .nombreServicio(muestra.getServicio())
                .idCatTipoServicio(muestra.getIdCatTipoServicio())
                .tipoFront(muestra.getTipoFront())
                .requiereReferencia(esPagoConReferencia)
                .requiereTelefono(!esPagoConReferencia && !esPinEntretenimientoOPrepago)
                .tieneDigitoVerificador(tieneDv)
                .tipoReferencia(muestra.getTipoReferencia())
                .telefonoPorDefecto(telefonoDefecto)
                .comisionServicio(comision)
                .leyendaAyuda(leyenda)
                .logoUrl(LogoServicioResolver.resolverLogoPath(idServicioStr))
                .productos(productosServicio)
                .build();
    }

    private String obtenerBearerToken() {
        return gestoPagoTokenService
                .obtenerTokenActivo(idDistribuidor, codigoDispositivo)
                .map(t -> {
                    String token = t.getToken();
                    if (token != null && token.startsWith("ENC:")) {
                        try {
                            return "Bearer " + gestoPagoTokenService.obtenerBearerTokenValido();
                        } catch (Exception ignored) {
                            // Fallback al token original almacenado si la obtencion del token descifrado falla
                        }
                    }
                    return "Bearer " + token;
                })
                .orElse(null);
    }

    private String invocarServicioConReintentos(String bearerToken) {
        for (int intento = 1; intento <= MAX_REINTENTOS; intento++) {
            try {
                return catProductClient.getProductList(bearerToken);
            } catch (FeignException.Unauthorized e) {
                log.warn("Token no autorizado al invocar getProductList");
                return null;
            } catch (Exception e) {
                log.error("Error invoking getProductList (intento {}): {}", intento, e.getMessage());
            }

            if (intento < MAX_REINTENTOS) {
                esperarEntreReintentos();
            }
        }
        return null;
    }

    private void esperarEntreReintentos() {
        try {
            Thread.sleep(ESPERA_ENTRE_REINTENTOS_MS);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private List<ProductoXml> deserializarXml(String xml) {
        try {
            Unmarshaller unmarshaller = JAXB_CONTEXT.createUnmarshaller();
            GestoPagoCatProductResponse response =
                    (GestoPagoCatProductResponse) unmarshaller.unmarshal(new StringReader(xml));

            List<ProductoXml> productos = (response.getProductos() != null) ? response.getProductos().getProductos() : null;
            if (productos == null) {
                return Collections.emptyList();
            }
            enriquecerLogos(productos);
            return productos;

        } catch (JAXBException e) {
            log.error("Error al deserializar XML del catalogo: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private void enriquecerLogos(List<ProductoXml> productos) {
        if (productos == null) {
            return;
        }
        for (ProductoXml p : productos) {
            if (p != null && (p.getLogoUrl() == null || p.getLogoUrl().isBlank())) {
                p.setLogoUrl(LogoServicioResolver.resolverLogoPath(p.getIdServicio()));
            }
        }
    }

    private static JAXBContext crearJaxbContext() {
        try {
            return JAXBContext.newInstance(GestoPagoCatProductResponse.class);
        } catch (JAXBException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    private void almacenarEnMongo(List<ProductoXml> productos) {
        try {
            catalogoRepository.deleteAll();

            CatalogoCacheDto nuevoCache = new CatalogoCacheDto();
            nuevoCache.setProductos(productos);
            nuevoCache.setFechaActualizacion(LocalDateTime.now(ZoneId.systemDefault()));
            nuevoCache.setTotalProductos(productos.size());

            catalogoRepository.save(nuevoCache);
            log.info("Catalogo GestoPago persistido exitosamente en MongoDB ({} productos)", productos.size());

        } catch (Exception e) {
            log.error("Error al almacenar catalogo en Mongo", e);
        }
    }
}

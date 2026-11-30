package com.proyecto.servicios.util;

import java.util.regex.Pattern;

/**
 * Mapeador centralizado de logotipos e iconos oficiales para servicios de GestoPago.
 */
public final class LogoServicioResolver {

    public static final String DEFAULT_SERVICE_ID = "79";
    private static final String GESTOPAGO_IMAGE_BASE_URL = "https://gestopago.portalventas.net/sistema/images/gestopago/servicios/";
    private static final Pattern SERVICE_ID_PATTERN = Pattern.compile("^\\d{1,10}$");

    private LogoServicioResolver() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static String normalizarIdServicio(String idServicio) {
        if (idServicio == null || idServicio.isBlank()) {
            return DEFAULT_SERVICE_ID;
        }
        String limpio = idServicio.trim();
        return SERVICE_ID_PATTERN.matcher(limpio).matches() ? limpio : DEFAULT_SERVICE_ID;
    }

    public static String resolverLogoPath(String idServicio) {
        return "/gestopago/servicios/" + normalizarIdServicio(idServicio) + "/logo";
    }

    public static String resolverLogoPath(Integer idServicio) {
        return resolverLogoPath(idServicio != null ? String.valueOf(idServicio) : null);
    }

    public static String resolverUrlCdnOficial(String idServicio) {
        return GESTOPAGO_IMAGE_BASE_URL + normalizarIdServicio(idServicio) + ".png";
    }

    public static String resolverUrlCdnDefault() {
        return GESTOPAGO_IMAGE_BASE_URL + DEFAULT_SERVICE_ID + ".png";
    }
}

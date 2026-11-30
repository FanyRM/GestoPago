package com.proyecto.servicios.model.gestopago.catalogo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ServicioReferenciaResponse {

    private Integer idServicio;
    private String nombreServicio;
    private String idCatTipoServicio;
    private String tipoFront;
    private boolean requiereReferencia;
    private boolean requiereTelefono;
    private boolean tieneDigitoVerificador;
    private String tipoReferencia;
    private String telefonoPorDefecto;
    private BigDecimal comisionServicio;
    private String leyendaAyuda;
    private String logoUrl;
    private List<ProductoXml> productos;
}

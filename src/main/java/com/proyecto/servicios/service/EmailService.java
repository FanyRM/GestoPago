package com.proyecto.servicios.service;

import com.proyecto.servicios.model.gestopago.sendtx.TicketPagoResponse;

public interface EmailService {

    void enviarCodigoOtp(String destinatario, String codigoOtp);

    void enviarComprobantePago(String destinatario, TicketPagoResponse ticket);

    void enviarNotificacionDictamenCuenta(String destinatario, String numeroCuenta, String estatus, String observacion);
}

package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.model.gestopago.sendtx.TicketPagoResponse;
import com.proyecto.servicios.security.LogSanitizer;
import com.proyecto.servicios.service.EmailService;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final RestTemplate restTemplate;

    @Value("${spring.mail.username:}")
    private String remitente = "";

    @Value("${app.email.resend-api-key:${RESEND_API_KEY:}}")
    private String resendApiKey = "";

    @Value("${app.email.brevo-api-key:${BREVO_API_KEY:}}")
    private String brevoApiKey = "";

    @Autowired
    public EmailServiceImpl(@Autowired(required = false) JavaMailSender mailSender) {
        this(mailSender, new RestTemplate());
    }

    public EmailServiceImpl(JavaMailSender mailSender, RestTemplate restTemplate) {
        this.mailSender = mailSender;
        this.restTemplate = restTemplate;
    }

    @Async
    @Override
    public void enviarCodigoOtp(String destinatario, String codigoOtp) {
        if (destinatario == null || destinatario.isBlank() || codigoOtp == null || codigoOtp.isBlank()) {
            return;
        }
        String asunto = "GestoPago Bank - Código de Seguridad 2FA";
        String contenidoPlano = "Estimado cliente,\n\n"
                + "Su código de verificación para acceso seguro a GestoPago Bank es:\n\n"
                + "   >>>  " + codigoOtp + "  <<<\n\n"
                + "Este código es de un solo uso.\n"
                + "Por motivos de seguridad, nunca comparta este código con nadie.\n\n"
                + "Atentamente,\nEquipo de Seguridad Transaccional\nGestoPago Bank";
        String contenidoHtml = construirHtmlOtp(codigoOtp);
        enviarCorreoMulticanal(destinatario, asunto, contenidoPlano, contenidoHtml);
    }

    @Async
    @Override
    public void enviarComprobantePago(String destinatario, TicketPagoResponse ticket) {
        if (destinatario == null || destinatario.isBlank() || ticket == null) {
            return;
        }
        String asunto = "GestoPago Bank - " + (ticket.getTitulo() != null ? ticket.getTitulo() : "Comprobante de Pago")
                + " (UPC " + ticket.getUpc() + ")";
        String contenidoPlano = "Comprobante de operación GestoPago Bank\n"
                + "Folio UPC: " + ticket.getUpc() + "\n"
                + "Servicio: " + ticket.getNombreServicio() + " - " + ticket.getNombreProducto() + "\n"
                + "Referencia/Teléfono: " + ticket.getReferenciaOTelefono() + "\n"
                + "Monto: $" + ticket.getMonto() + " MXN\n"
                + "Autorización: " + ticket.getNumeroAutorizacion() + "\n"
                + "Estatus: " + ticket.getEstatusDescripcion() + "\n";
        String contenidoHtml = "<div style=\"font-family:sans-serif;background:#0F172A;color:#F8FAFC;padding:24px;border-radius:12px;\">"
                + "<h2 style=\"color:#38BDF8;\">" + ticket.getTitulo() + "</h2>"
                + "<p><strong>Folio UPC:</strong> " + ticket.getUpc() + "</p>"
                + "<p><strong>Servicio:</strong> " + ticket.getNombreServicio() + " - " + ticket.getNombreProducto() + "</p>"
                + "<p><strong>Referencia / Teléfono:</strong> " + ticket.getReferenciaOTelefono() + "</p>"
                + "<p><strong>Cuenta:</strong> " + ticket.getNumeroCuenta() + "</p>"
                + "<p><strong>Monto:</strong> $" + ticket.getMonto() + " MXN</p>"
                + "<p><strong>Autorización:</strong> " + ticket.getNumeroAutorizacion() + "</p>"
                + "<p><strong>Estatus:</strong> " + ticket.getEstatusDescripcion() + "</p>"
                + "<hr style=\"border-color:#334155;\"/>"
                + "<small style=\"color:#94A3B8;\">" + ticket.getLeyenda() + "</small>"
                + "</div>";
        enviarCorreoMulticanal(destinatario, asunto, contenidoPlano, contenidoHtml);
    }

    @Async
    @Override
    public void enviarNotificacionDictamenCuenta(String destinatario, String numeroCuenta, String estatus, String observacion) {
        if (destinatario == null || destinatario.isBlank()) {
            return;
        }
        String cuentaMask = LogSanitizer.maskAccount(numeroCuenta);
        String asunto = "GestoPago Bank - Actualización de Estatus de Cuenta (" + estatus + ")";
        String obsTexto = (observacion != null && !observacion.isBlank()) ? ("\nObservación: " + observacion) : "";
        String contenidoPlano = "Estimado cliente,\n\n"
                + "El estatus de su cuenta de ahorro " + cuentaMask + " ha sido actualizado a: " + estatus + "."
                + obsTexto + "\n\nAtentamente,\nGestoPago Bank";
        String contenidoHtml = "<div style=\"font-family:sans-serif;background:#0F172A;color:#F8FAFC;padding:24px;border-radius:12px;\">"
                + "<h2 style=\"color:#38BDF8;\">Dictamen de Cuenta de Ahorro</h2>"
                + "<p>Su cuenta <strong>" + cuentaMask + "</strong> ahora tiene el estatus: <strong>" + estatus + "</strong>.</p>"
                + ((observacion != null && !observacion.isBlank()) ? "<p><strong>Observación:</strong> " + observacion + "</p>" : "")
                + "</div>";
        enviarCorreoMulticanal(destinatario, asunto, contenidoPlano, contenidoHtml);
    }

    private void enviarCorreoMulticanal(String destinatario, String asunto, String contenidoPlano, String contenidoHtml) {
        if (resendApiKey != null && !resendApiKey.trim().isEmpty()
                && enviarConResend(destinatario, asunto, contenidoPlano, contenidoHtml)) {
            return;
        }
        if (brevoApiKey != null && !brevoApiKey.trim().isEmpty()
                && enviarConBrevo(destinatario, asunto, contenidoPlano, contenidoHtml)) {
            return;
        }
        enviarConSmtp(destinatario, asunto, contenidoPlano, contenidoHtml);
    }

    private String construirHtmlOtp(String codigoOtp) {
        return """
            <!DOCTYPE html>
            <html lang="es">
            <head><meta charset="UTF-8"><title>Código de Verificación - GestoPago Bank</title></head>
            <body style="margin:0;padding:24px;background-color:#0B0F19;font-family:sans-serif;color:#F8FAFC;">
              <div style="max-width:520px;margin:0 auto;background:#0F172A;border-radius:16px;padding:32px;text-align:center;">
                <h1 style="color:#38BDF8;font-size:20px;margin:0 0 8px;">GESTOPAGO BANK</h1>
                <h2 style="color:#FFFFFF;font-size:18px;margin:0 0 16px;">Código de Seguridad 2FA</h2>
                <p style="color:#94A3B8;font-size:14px;">Utilice el siguiente código único para verificar su identidad:</p>
                <div style="background:rgba(56,189,248,0.1);border:2px dashed #0284C7;border-radius:12px;padding:16px 24px;margin:20px auto;display:inline-block;">
                  <span style="font-family:monospace;font-size:32px;font-weight:800;letter-spacing:10px;color:#38BDF8;">{{CODIGO_OTP}}</span>
                </div>
                <p style="color:#FCD34D;font-size:12px;">Este código es confidencial y de un solo uso.</p>
              </div>
            </body>
            </html>
            """.replace("{{CODIGO_OTP}}", codigoOtp);
    }

    private boolean enviarConResend(String destinatario, String asunto, String contenidoPlano, String contenidoHtml) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(resendApiKey.trim());

            String sender = (remitente != null && remitente.contains("@") && !remitente.endsWith("@gmail.com"))
                    ? remitente
                    : "GestoPago Bank <onboarding@resend.dev>";

            Map<String, Object> body = new HashMap<>();
            body.put("from", sender);
            body.put("to", Collections.singletonList(destinatario));
            body.put("subject", asunto);
            body.put("text", contenidoPlano);
            body.put("html", contenidoHtml);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            restTemplate.postForEntity("https://api.resend.com/emails", request, String.class);
            log.info("[EMAIL] Correo enviado exitosamente via Resend HTTPS API");
            return true;
        } catch (Exception e) {
            log.warn("[EMAIL RESEND] No se pudo enviar via Resend: {}", LogSanitizer.sanitize(e.getMessage()));
            return false;
        }
    }

    private boolean enviarConBrevo(String destinatario, String asunto, String contenidoPlano, String contenidoHtml) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("api-key", brevoApiKey.trim());

            String senderEmail = (remitente != null && !remitente.trim().isEmpty())
                    ? remitente.trim()
                    : "no-reply@gestopagobank.com";

            Map<String, Object> body = new HashMap<>();
            body.put("sender", Map.of("name", "GestoPago Bank", "email", senderEmail));
            body.put("to", List.of(Map.of("email", destinatario)));
            body.put("subject", asunto);
            body.put("textContent", contenidoPlano);
            body.put("htmlContent", contenidoHtml);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            restTemplate.postForEntity("https://api.brevo.com/v3/smtp/email", request, String.class);
            log.info("[EMAIL] Correo enviado exitosamente via Brevo HTTPS API");
            return true;
        } catch (Exception e) {
            log.warn("[EMAIL BREVO] No se pudo enviar via Brevo: {}", LogSanitizer.sanitize(e.getMessage()));
            return false;
        }
    }

    private void enviarConSmtp(String destinatario, String asunto, String contenidoPlano, String contenidoHtml) {
        if (mailSender == null) {
            log.debug("[EMAIL SMTP] JavaMailSender no configurado; se omite envio SMTP");
            return;
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            if (remitente != null && !remitente.trim().isEmpty()) {
                helper.setFrom(remitente.trim(), "GestoPago Bank");
            }
            helper.setTo(destinatario);
            helper.setSubject(asunto);
            helper.setText(contenidoPlano, contenidoHtml);
            mailSender.send(mimeMessage);
            log.info("[EMAIL] Correo enviado exitosamente via SMTP");
        } catch (Exception e) {
            log.warn("[EMAIL SMTP] No se pudo enviar via SMTP: {}", LogSanitizer.sanitize(e.getMessage()));
        }
    }
}

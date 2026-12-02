package com.proyecto.servicios.service;

import com.proyecto.servicios.exception.ProveedorExternoException;
import com.proyecto.servicios.exception.RegistroValidacionException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.naming.Context;
import javax.naming.NameNotFoundException;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.util.Hashtable;
import java.util.Map;

@Slf4j
@Component
public class EmailDomainValidator {

    @Value("${app.registration.email-mx-validation.enabled:true}")
    private boolean mxValidationEnabled;

    @Value("${app.registration.email-mx-validation.timeout-ms:2000}")
    private int timeoutMillis;

    public void validarDominioCorreo(String correo) {
        if (!mxValidationEnabled) {
            return;
        }
        String dominio = correo.substring(correo.lastIndexOf('@') + 1);
        DirContext context = null;
        try {
            Hashtable<String, String> environment = new Hashtable<>();
            environment.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.dns.DnsContextFactory");
            environment.put(Context.PROVIDER_URL, "dns:");
            environment.put("com.sun.jndi.dns.timeout.initial", Integer.toString(Math.max(250, timeoutMillis)));
            environment.put("com.sun.jndi.dns.timeout.retries", "1");
            context = new InitialDirContext(environment);

            if (!consultarRegistros(context, dominio, "MX")
                    && !consultarRegistros(context, dominio, "A", "AAAA")) {
                throw new RegistroValidacionException(
                        "Hay campos que requieren corrección.",
                        Map.of("correoElectronico", "El dominio del correo no tiene registros de correo válidos."));
            }
        } catch (NamingException ex) {
            throw new ProveedorExternoException("No fue posible verificar el dominio del correo. Intente nuevamente.");
        } finally {
            if (context != null) {
                try {
                    context.close();
                } catch (NamingException ex) {
                    log.warn("No se pudo cerrar el contexto DNS de validación de correo.");
                }
            }
        }
    }

    private boolean consultarRegistros(DirContext context, String dominio, String... nombres)
            throws NamingException {
        try {
            Attributes attributes = context.getAttributes(dominio, nombres);
            for (String nombre : nombres) {
                Attribute atributo = attributes.get(nombre);
                if (atributo != null && atributo.size() > 0) {
                    return true;
                }
            }
            return false;
        } catch (NameNotFoundException ex) {
            return false;
        }
    }
}

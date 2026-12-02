package com.proyecto.servicios.service.Impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.entity.sf.Cliente;
import com.proyecto.servicios.entity.sf.RegistroIdempotencia;
import com.proyecto.servicios.exception.DuplicateResourceException;
import com.proyecto.servicios.model.ClienteDisponibilidadRequest;
import com.proyecto.servicios.model.ClienteRequest;
import com.proyecto.servicios.repositorys.catalogo.CatalogoEstadoCivilRepository;
import com.proyecto.servicios.repositorys.catalogo.CatalogoOcupacionRepository;
import com.proyecto.servicios.repositorys.catalogo.CatalogoPaisRepository;
import com.proyecto.servicios.repositorys.sf.ClienteRepository;
import com.proyecto.servicios.repositorys.sf.RegistroIdempotenciaRepository;
import com.proyecto.servicios.repositorys.seguridad.UsuarioRepository;
import com.proyecto.servicios.security.AuthenticatedUserService;
import com.proyecto.servicios.service.EmailDomainValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteServiceImplRegistrationTest {

    @Mock
    private ClienteRepository clienteRepository;
    @Mock
    private CatalogoPaisRepository paisRepository;
    @Mock
    private CatalogoEstadoCivilRepository estadoCivilRepository;
    @Mock
    private CatalogoOcupacionRepository ocupacionRepository;
    @Mock
    private RegistroIdempotenciaRepository idempotenciaRepository;
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    @Mock
    private AuthenticatedUserService authenticatedUserService;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private EmailDomainValidator emailDomainValidator;

    @InjectMocks
    private ClienteServiceImpl service;

    @Test
    void mismaClaveYDatos_reproduceRegistroExistente() throws Exception {
        ClienteRequest request = new ClienteRequest();
        request.setCorreoElectronico("persona@example.com");
        request.setCurp("HELC900510HMCRSN02");
        request.setRfc("HELC900510AB1");
        String hash = huella(request);

        Cliente cliente = new Cliente();
        cliente.setId(42);
        cliente.setNombre("Carlos");
        RegistroIdempotencia registro = new RegistroIdempotencia();
        registro.setRequestHash(hash);
        registro.setCliente(cliente);
        when(idempotenciaRepository.findById("registro-42")).thenReturn(Optional.of(registro));

        assertEquals(42, service.registrarCliente(request, "registro-42").getId());
        verify(clienteRepository, never()).findByCurp(request.getCurp());
    }

    @Test
    void mismaClaveConDatosDistintos_devuelveConflicto() throws Exception {
        ClienteRequest request = new ClienteRequest();
        request.setCorreoElectronico("persona@example.com");
        request.setCurp("HELC900510HMCRSN02");
        request.setRfc("HELC900510AB1");
        RegistroIdempotencia registro = new RegistroIdempotencia();
        registro.setRequestHash(huella(request));
        when(idempotenciaRepository.findById("registro-42")).thenReturn(Optional.of(registro));
        request.setCorreoElectronico("otra@example.com");

        assertThrows(DuplicateResourceException.class,
                () -> service.registrarCliente(request, "registro-42"));
    }

    @Test
    void verificarDisponibilidad_normalizaCorreoYCompruebaTelefonoConLada() {
        ClienteDisponibilidadRequest request = new ClienteDisponibilidadRequest();
        request.setCorreoElectronico(" Persona@Example.com ");
        request.setLadaMovil(52);
        request.setTelefonoMovil("5512345678");
        when(clienteRepository.existsByCorreo("persona@example.com")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("persona@example.com")).thenReturn(false);
        when(clienteRepository.existsByLadaMovilAndTelefonoMovil(52, 5512345678L)).thenReturn(false);

        var result = service.verificarDisponibilidadRegistro(request);

        assertTrue(result.correoDisponible());
        assertTrue(result.telefonoDisponible());
    }

    @Test
    void verificarDisponibilidad_identificaCorreoYTelefonoDuplicados() {
        ClienteDisponibilidadRequest request = new ClienteDisponibilidadRequest();
        request.setCorreoElectronico("persona@example.com");
        request.setLadaMovil(1);
        request.setTelefonoMovil("1234567890");
        when(clienteRepository.existsByCorreo("persona@example.com")).thenReturn(true);
        when(clienteRepository.existsByLadaMovilAndTelefonoMovil(1, 1234567890L)).thenReturn(true);

        var result = service.verificarDisponibilidadRegistro(request);

        assertFalse(result.correoDisponible());
        assertFalse(result.telefonoDisponible());
    }

    private String huella(ClienteRequest request) throws Exception {
        byte[] content = objectMapper.writeValueAsBytes(request);
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
    }
}

package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.controller.GestoPagoServicioController;
import com.proyecto.servicios.entity.gestopago.EstatusTransaccion;
import com.proyecto.servicios.entity.gestopago.TransaccionServicio;
import com.proyecto.servicios.entity.seguridad.MfaChallenge;
import com.proyecto.servicios.entity.seguridad.TipoDesafioMfa;
import com.proyecto.servicios.entity.seguridad.Usuario;
import com.proyecto.servicios.entity.sf.Cliente;
import com.proyecto.servicios.model.GenericResponse;
import com.proyecto.servicios.model.gestopago.catalogo.CatalogoCacheDto;
import com.proyecto.servicios.model.gestopago.catalogo.ProductoXml;
import com.proyecto.servicios.model.gestopago.catalogo.ServicioReferenciaResponse;
import com.proyecto.servicios.model.gestopago.sendtx.SendTxRequest;
import com.proyecto.servicios.model.gestopago.sendtx.TicketPagoResponse;
import com.proyecto.servicios.model.seguridad.ClientMetadata;
import com.proyecto.servicios.model.seguridad.PinCambioRequest;
import com.proyecto.servicios.model.seguridad.PinConfiguracionRequest;
import com.proyecto.servicios.repositorys.gestopago.TransaccionServicioRepository;
import com.proyecto.servicios.repositorys.mongo.CatalogoProductoRepository;
import com.proyecto.servicios.repositorys.seguridad.MfaChallengeRepository;
import com.proyecto.servicios.repositorys.seguridad.UsuarioRepository;
import com.proyecto.servicios.repositorys.sf.CuentaRepository;
import com.proyecto.servicios.security.AuthenticatedUserService;
import com.proyecto.servicios.security.JwtService;
import com.proyecto.servicios.security.LoginRateLimiter;
import com.proyecto.servicios.security.TotpService;
import com.proyecto.servicios.service.CatalogoProductoService;
import com.proyecto.servicios.service.EmailService;
import com.proyecto.servicios.service.EncryptionHelper;
import com.proyecto.servicios.service.GestoPagoSendTxService;
import com.proyecto.servicios.util.LogoServicioResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas unitarias de mejoras: Ticket, Logos, Referencia, OTP Email, Reset 2FA y PIN Transaccional")
class NuevasMejorasGestoPagoTest {

        @Mock
        private CatalogoProductoRepository catalogoRepository;
        @Mock
        private TransaccionServicioRepository transaccionRepository;
        @Mock
        private CuentaRepository cuentaRepository;
        @Mock
        private AuthenticatedUserService authenticatedUserService;
        @Mock
        private TotpService totpService;
        @Mock
        private EncryptionHelper encryptionHelper;
        @Mock
        private MfaChallengeRepository mfaChallengeRepository;
        @Mock
        private UsuarioRepository usuarioRepository;
        @Mock
        private EmailService emailService;
        @Mock
        private PasswordEncoder passwordEncoder;

        @AfterEach
        void limpiarContexto() {
                SecurityContextHolder.clearContext();
        }

        @Test
        @DisplayName("LogoServicioResolver y GestoPagoServicioController sirven PNG con fallback a 79.png y metadata de referencia")
        void gestoPagoServicioController_logoYReferencia() {
                RestTemplate restTemplate = mock(RestTemplate.class);
                CatalogoProductoService catalogoService = mock(CatalogoProductoService.class);
                GestoPagoServicioController controller = new GestoPagoServicioController(catalogoService, restTemplate);

                byte[] pngBytes = new byte[] { (byte) 0x89, 0x50, 0x4E, 0x47 };
                when(restTemplate.getForObject(LogoServicioResolver.resolverUrlCdnOficial("9999"), byte[].class))
                                .thenThrow(new RuntimeException("404 Not Found"));
                when(restTemplate.getForObject(LogoServicioResolver.resolverUrlCdnDefault(), byte[].class))
                                .thenReturn(pngBytes);

                ResponseEntity<byte[]> logoResp = controller.obtenerLogoServicio("9999");
                assertEquals(HttpStatus.OK, logoResp.getStatusCode());
                assertArrayEquals(pngBytes, logoResp.getBody());

                ServicioReferenciaResponse refInfo = ServicioReferenciaResponse.builder()
                                .idServicio(500)
                                .nombreServicio("CFE")
                                .requiereReferencia(true)
                                .logoUrl("/gestopago/servicios/500/logo")
                                .build();
                when(catalogoService.obtenerInfoReferenciaServicio(500)).thenReturn(refInfo);

                ResponseEntity<GenericResponse<ServicioReferenciaResponse>> refResp = controller
                                .obtenerReferenciaServicio(500);
                assertEquals(HttpStatus.OK, refResp.getStatusCode());
                assertNotNull(refResp.getBody());
                assertEquals("CFE", refResp.getBody().getData().getNombreServicio());
                assertTrue(refResp.getBody().getData().isRequiereReferencia());
        }

        @Test
        @DisplayName("CatalogoProductoServiceImpl.obtenerInfoReferenciaServicio extrae reglas y productos del servicio")
        void catalogoProductoService_obtenerInfoReferenciaServicio() {
                CatalogoProductoServiceImpl service = new CatalogoProductoServiceImpl(null, catalogoRepository, null);

                ProductoXml cfe = new ProductoXml();
                cfe.setIdServicio("500");
                cfe.setIdProducto("5001");
                cfe.setServicio("CFE");
                cfe.setNombreProducto("CFE Recibo Luz");
                cfe.setTipoFront("2");
                cfe.setHasDigitoVerificador("1");
                cfe.setLegend("Ingrese los 12 digitos de su recibo CFE");

                CatalogoCacheDto cache = new CatalogoCacheDto();
                cache.setProductos(List.of(cfe));
                cache.setTotalProductos(1);
                when(catalogoRepository.findTopByOrderByFechaActualizacionDesc()).thenReturn(Optional.of(cache));

                ServicioReferenciaResponse info = service.obtenerInfoReferenciaServicio(500);
                assertEquals(500, info.getIdServicio());
                assertEquals("CFE", info.getNombreServicio());
                assertTrue(info.isRequiereReferencia());
                assertFalse(info.isRequiereTelefono());
                assertTrue(info.isTieneDigitoVerificador());
                assertEquals("Ingrese los 12 digitos de su recibo CFE", info.getLeyendaAyuda());
                assertEquals("/gestopago/servicios/500/logo", info.getLogoUrl());
                assertEquals(1, info.getProductos().size());
        }

        @Test
        @DisplayName("PagoServicioServiceImpl genera TicketPagoResponse con cuenta enmascarada y valida PIN transaccional")
        void pagoServicioService_generarTicketYValidarPin() {
                PagoServicioServiceImpl pagoService = new PagoServicioServiceImpl(
                                mock(CatalogoProductoService.class),
                                mock(TransaccionPersistenceService.class),
                                mock(GestoPagoSendTxService.class),
                                transaccionRepository,
                                cuentaRepository,
                                authenticatedUserService);
                pagoService.setPasswordEncoder(passwordEncoder);

                Cliente cliente = new Cliente();
                cliente.setId(10);
                cliente.setActivo(true);

                Usuario usuario = new Usuario();
                usuario.setId(1L);
                usuario.setCorreo("cliente@banco.com");
                usuario.setRol(AuthenticatedUserService.ROLE_CLIENTE);
                usuario.setActivo(true);
                usuario.setCliente(cliente);
                usuario.setPinTransaccionalHash("$2a$10$pinHash");

                TransaccionServicio tx = new TransaccionServicio();
                tx.setId(77L);
                tx.setUpc("1234567890");
                tx.setNumeroCuenta("1234567890");
                tx.setIdServicio(2284);
                tx.setNombreServicio("Telcel");
                tx.setIdProducto(14302);
                tx.setNombreProducto("Telcel $100");
                tx.setMonto(new BigDecimal("100.00"));
                tx.setTelefono("5512345678");
                tx.setNumAutorizacion("AUT-123");
                tx.setFolioProveedor("TX-456");
                tx.setEstatus(EstatusTransaccion.EXITOSA);
                tx.setCliente(cliente);
                tx.setFechaCreacion(LocalDateTime.now());

                when(authenticatedUserService.obtenerUsuarioAutenticadoActivo()).thenReturn(usuario);
                when(transaccionRepository.findByUpc("1234567890")).thenReturn(Optional.of(tx));

                TicketPagoResponse ticket = pagoService.generarTicketPorUpc("1234567890");
                assertEquals("COMPROBANTE OFICIAL DE PAGO", ticket.getTitulo());
                assertEquals("PAGADO / APROBADO", ticket.getEstatusDescripcion());
                assertEquals("****7890", ticket.getNumeroCuenta());
                assertEquals("AUT-123", ticket.getNumeroAutorizacion());
                assertEquals("/gestopago/servicios/2284/logo", ticket.getLogoUrl());

                // Si el usuario tiene PIN configurado y envia un PIN incorrecto, rechaza antes
                // de debitar
                when(authenticatedUserService.esCliente(usuario)).thenReturn(true);
                when(passwordEncoder.matches("9999", "$2a$10$pinHash")).thenReturn(false);

                SendTxRequest reqPinInvalido = SendTxRequest.builder()
                                .numeroCuenta("1234567890")
                                .idServicio(2284)
                                .idProducto(14302)
                                .montoPago(new BigDecimal("100.00"))
                                .telefono("5512345678")
                                .pinTransaccional("9999")
                                .build();

                assertThrows(BadCredentialsException.class,
                                () -> pagoService.procesarPagoServicio(reqPinInvalido, null));
        }

        @Test
        @DisplayName("MfaService envia OTP por correo, permite verificar con dicho OTP y soporta reset de 2FA por ADMIN")
        void mfaService_otpPorCorreoYResetAdmin() {
                MfaService mfaService = new MfaService(totpService, encryptionHelper, mfaChallengeRepository,
                                usuarioRepository);
                mfaService.setEmailService(emailService);

                Usuario usuario = new Usuario();
                usuario.setId(5L);
                usuario.setCorreo("cliente@banco.com");
                usuario.setTotpHabilitado(true);
                usuario.setTotpSecretEnc("ENC:secreto");

                MfaChallenge challenge = new MfaChallenge();
                challenge.setId(100L);
                challenge.setUsuario(usuario);
                challenge.setTipo(TipoDesafioMfa.VERIFICATION);
                challenge.setIntentos(0);
                challenge.setConsumido(false);
                challenge.setExpiraEn(LocalDateTime.now().plusMinutes(5));

                when(mfaChallengeRepository.findWithUsuarioByChallengeHash(anyString()))
                                .thenReturn(Optional.of(challenge));

                String correoMask = mfaService.enviarOtpPorCorreo("challenge-token-valido-12345");
                assertEquals("cl•••••@banco.com", correoMask);
                assertNotNull(challenge.getOtpCorreoHash());

                ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
                verify(emailService).enviarCodigoOtp(eq("cliente@banco.com"), otpCaptor.capture());
                String codigoEnviado = otpCaptor.getValue();
                assertTrue(codigoEnviado.matches("^\\d{6}$"));

                // Verificar que validarDesafioYCodigo acepta el OTP enviado por correo aunque
                // TOTP de app no coincida
                when(encryptionHelper.decryptToString("secreto")).thenReturn("BASE32SECRET");
                when(totpService.verificarCodigoConPaso(eq("BASE32SECRET"), eq(codigoEnviado), any()))
                                .thenReturn(Optional.empty());

                Usuario verificado = mfaService.validarDesafioYCodigo("challenge-token-valido-12345", codigoEnviado);
                assertEquals(usuario, verificado);
                assertTrue(challenge.isConsumido());
                assertNull(challenge.getOtpCorreoHash());

                // Reset administrativo de 2FA
                mfaService.resetearTotpPorAdmin(usuario);
                assertFalse(usuario.isTotpHabilitado());
                assertNull(usuario.getTotpSecretEnc());
                verify(mfaChallengeRepository).invalidarActivosPorUsuarioId(5L);
                verify(usuarioRepository).save(usuario);
        }

        @Test
        @DisplayName("AuthServiceImpl configura PIN, cambia PIN con 2FA, verifica sesion y ejecuta reset 2FA admin")
        void authService_pinYReset2fa() {
                MfaService mfaMock = mock(MfaService.class);
                RefreshTokenService refreshMock = mock(RefreshTokenService.class);
                LoginAuditService auditMock = mock(LoginAuditService.class);
                LoginRateLimiter limiterMock = mock(LoginRateLimiter.class);
                JwtService jwtMock = mock(JwtService.class);

                AuthServiceImpl authService = new AuthServiceImpl(
                                usuarioRepository, passwordEncoder, jwtMock, refreshMock, auditMock, limiterMock,
                                mfaMock);

                Usuario usuario = new Usuario();
                usuario.setId(7L);
                usuario.setCorreo("cliente@banco.com");
                usuario.setPasswordHash("$2a$10$passHash");
                usuario.setRol("ROLE_CLIENTE");
                usuario.setActivo(true);
                usuario.setTotpHabilitado(true);

                SecurityContextHolder.getContext().setAuthentication(
                                new UsernamePasswordAuthenticationToken("cliente@banco.com", null, List.of()));
                when(usuarioRepository.findWithClienteByCorreo("cliente@banco.com")).thenReturn(Optional.of(usuario));
                when(passwordEncoder.encode("1234")).thenReturn("$2a$10$pin1234");

                // 1. Configurar PIN inicial (sin tener PIN previo)
                authService.configurarPinTransaccional(new PinConfiguracionRequest("1234", null),
                                ClientMetadata.desconocido());
                assertEquals("$2a$10$pin1234", usuario.getPinTransaccionalHash());
                assertTrue(usuario.tienePinConfigurado());

                // 2. Cambiar PIN con contraseña + 2FA
                when(passwordEncoder.matches("MiPass123!", "$2a$10$passHash")).thenReturn(true);
                when(passwordEncoder.encode("5678")).thenReturn("$2a$10$pin5678");
                authService.cambiarPinConSeguridad(
                                new PinCambioRequest("MiPass123!", "654321", "5678"), ClientMetadata.desconocido());
                verify(mfaMock).validarCodigoDirectoEnLogin(usuario, "654321");
                assertEquals("$2a$10$pin5678", usuario.getPinTransaccionalHash());

                // 3. Verificar sesión actual
                Map<String, Object> sesion = authService.verificarSesionActual();
                assertEquals("cliente@banco.com", sesion.get("correo"));
                assertEquals(true, sesion.get("tienePin"));

                // 4. Reset 2FA por Admin
                authService.resetear2faPorAdmin("cliente@banco.com", ClientMetadata.desconocido());
                verify(mfaMock).resetearTotpPorAdmin(usuario);
                verify(refreshMock).revocarTodasLasSesiones(7L);
                verify(
                                auditMock,
                                org.mockito.Mockito.atLeastOnce()).registrarEvento(eq(usuario), eq("cliente@banco.com"),
                                                anyString(), eq(true), any(), anyString());
        }

        @Test
        @DisplayName("Compatibilidad Postman GestoPago: tipoFront=2 trata precio como comision, idCatTipoServicio 10/11 usa #1111111111 y XML extrae PIN/legend")
        void compatibilidadEspecificacionPostmanGestoPago() {
                CatalogoProductoService catalogoService = mock(CatalogoProductoService.class);
                TransaccionPersistenceService persistenceService = mock(TransaccionPersistenceService.class);
                GestoPagoSendTxService sendTxService = mock(GestoPagoSendTxService.class);

                PagoServicioServiceImpl pagoService = new PagoServicioServiceImpl(
                                catalogoService, persistenceService, sendTxService,
                                transaccionRepository, cuentaRepository, authenticatedUserService);
                org.springframework.test.util.ReflectionTestUtils.setField(pagoService, "unidadDistribuidor", "083");
                org.springframework.test.util.ReflectionTestUtils.setField(pagoService, "montoMinimoPermitido",
                                new BigDecimal("1.00"));
                org.springframework.test.util.ReflectionTestUtils.setField(pagoService, "montoMaximoPermitido",
                                new BigDecimal("50000.00"));

                Cliente cliente = new Cliente();
                cliente.setId(10);
                cliente.setActivo(true);
                Usuario usuario = new Usuario();
                usuario.setId(1L);
                usuario.setCorreo("cliente@banco.com");
                usuario.setRol(AuthenticatedUserService.ROLE_CLIENTE);
                usuario.setActivo(true);
                usuario.setCliente(cliente);

                when(authenticatedUserService.obtenerUsuarioAutenticadoActivo()).thenReturn(usuario);
                when(authenticatedUserService.esCliente(usuario)).thenReturn(true);

                // Caso 1: AGUAKAN (tipoFront=2, precio="10.0" que es comision) permite pagar un
                // recibo de $601.99
                ProductoXml aguakan = new ProductoXml();
                aguakan.setIdServicio("56");
                aguakan.setIdProducto("185");
                aguakan.setServicio("AGUAKAN (Cancun)");
                aguakan.setNombreProducto("Agua Cancun");
                aguakan.setIdCatTipoServicio("15");
                aguakan.setTipoFront("2");
                aguakan.setPrecio("10.0");
                aguakan.setTipoReferencia("c");
                when(catalogoService.validarYObtenerProducto(56, 185)).thenReturn(aguakan);

                TransaccionServicio txEnProceso = new TransaccionServicio();
                txEnProceso.setId(88L);
                txEnProceso.setUpc("1122334455");
                txEnProceso.setNumeroCuenta("1234567890");
                txEnProceso.setIdServicio(56);
                txEnProceso.setIdProducto(185);
                txEnProceso.setMonto(new BigDecimal("601.99"));
                txEnProceso.setTelefono("1111111111");
                txEnProceso.setReferencia("55407904123858397300040005100051");
                txEnProceso.setEstatus(EstatusTransaccion.EN_PROCESO);
                when(persistenceService.reservarYDebitarSaldo(any(), anyString(), anyString(), any(), eq(56), eq(185),
                                eq(new BigDecimal("601.99")), eq("1111111111"), eq("55407904123858397300040005100051")))
                                .thenReturn(txEnProceso);

                GestoPagoSendTxServiceImpl realParser = new GestoPagoSendTxServiceImpl(
                                null, mock(EncryptionHelper.class), new com.fasterxml.jackson.databind.ObjectMapper());
                String xmlPin = """
                                <?xml version='1.0' encoding='UTF-8'?>
                                <RESPONSE>
                                    <ID_TX>291676393</ID_TX>
                                    <NUM_AUTORIZACION>65765544</NUM_AUTORIZACION>
                                    <COMISION>10.0</COMISION>
                                    <MENSAJE>
                                        <CODIGO>01</CODIGO>
                                        <PIN>40919958</PIN>
                                        <legend><![CDATA[Visita www.netflix.com/codigo]]></legend>
                                        <TEXTO>Operacion realizada con exito</TEXTO>
                                    </MENSAJE>
                                </RESPONSE>
                                """;
                var parsedResult = realParser.interpretarRespuestaProveedor(xmlPin, "1122334455");
                assertEquals("40919958", parsedResult.getPin());
                assertEquals("10.0", parsedResult.getComision());
                assertTrue(parsedResult.getMensaje().contains("PIN: 40919958"));

                when(sendTxService.ejecutarTransaccion(any())).thenReturn(parsedResult);
                when(persistenceService.confirmarExito(eq(88L), any())).thenReturn(txEnProceso);

                SendTxRequest reqAguakan = SendTxRequest.builder()
                                .numeroCuenta("1234567890")
                                .idServicio(56)
                                .idProducto(185)
                                .montoPago(new BigDecimal("601.99"))
                                .referencia("55407904123858397300040005100051")
                                .build();

                var resp = pagoService.procesarPagoServicio(reqAguakan, null);
                assertNotNull(resp);
                verify(persistenceService).reservarYDebitarSaldo(any(), eq("1234567890"), anyString(), eq(aguakan),
                                eq(56), eq(185), eq(new BigDecimal("601.99")), eq("1111111111"),
                                eq("55407904123858397300040005100051"));
        }
}

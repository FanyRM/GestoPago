package com.proyecto.servicios.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.exception.ClienteNoEncontradoException;
import com.proyecto.servicios.exception.GlobalExceptionHandler;
import com.proyecto.servicios.exception.RegistroDuplicadoException;
import com.proyecto.servicios.model.*;
import com.proyecto.servicios.service.IClienteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ClienteControllerTest {

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Mock
    private IClienteService clienteService;

    @InjectMocks
    private ClienteController clienteController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(clienteController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /clientes - Registro exitoso devuelve 201 Created y estructura GenericResponse")
    void registrarCliente_exitoso() throws Exception {
        ClienteRequest request = new ClienteRequest();
        request.setNombre("Carlos");
        request.setApellidoPaterno("Hernández");
        request.setApellidoMaterno("López");
        request.setFechaNacimiento(LocalDate.of(1990, 5, 10));
        request.setPassword("Segura123#");
        request.setCurp("HELC900510HMCRSN02");
        request.setRfc("HELC900510AB1");
        request.setSexo('H');
        request.setIdNacionalidad(1);
        request.setIdEstadoCivil(1);
        request.setCorreoElectronico("carlos@mail.com");
        request.setLadaMovil(521);
        request.setTelefonoMovil("2468135790");
        request.setIdOcupacion(1);
        request.setIngresoMensual(new BigDecimal("25000.00"));
        request.setCalle("Av. Reforma");
        request.setNumeroExterior("100");
        request.setColonia("Juárez");
        request.setMunicipio("Cuauhtémoc");
        request.setEstado("CDMX");
        request.setCodigoPostal("06600");
        request.setIdPais(1);

        ClienteResponse response = ClienteResponse.builder()
                .id(1)
                .nombre("Carlos")
                .curp("HELC900510HMCRSN02")
                .rfc("HELC900510AB1")
                .numeroCuentaAsignada("CTA1234567")
                .activo(true)
                .idPais(1)
                .pais("México")
                .codigoIsoPais("MEX")
                .ladaPais("52")
                .idNacionalidad(1)
                .nacionalidad("Mexicana")
                .build();

        when(clienteService.registrarCliente(any(ClienteRequest.class), eq("registro-1"))).thenReturn(response);

        mockMvc.perform(post("/clientes")
                        .header("Idempotency-Key", "registro-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value(200))
                .andExpect(jsonPath("$.estatus").value("EXITO"))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.numeroCuentaAsignada").value("CTA1234567"))
                .andExpect(jsonPath("$.data.pais").value("México"))
                .andExpect(jsonPath("$.data.ladaPais").value("52"))
                .andExpect(jsonPath("$.data.nacionalidad").value("Mexicana"));
    }

    @Test
    @DisplayName("POST /clientes - Error de validación devuelve 400 Bad Request sin llegar al servicio")
    void registrarCliente_validacionFallida() throws Exception {
        ClienteRequest requestInvalido = new ClienteRequest();
        // Campos obligatorios faltantes

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestInvalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400))
                .andExpect(jsonPath("$.estatus").value("ERROR"))
                .andExpect(jsonPath("$.mensaje").value("Error de validación en los campos de entrada"))
                .andExpect(jsonPath("$.data").isMap());

        verify(clienteService, never()).registrarCliente(any());
    }

    @Test
    @DisplayName("POST /clientes/consultar - Consulta con RequestBody devuelve 200 OK")
    void consultarClientes_conFiltros() throws Exception {
        ClienteConsultaRequest request = ClienteConsultaRequest.builder()
                .curp("HELC900510HMCRSN02")
                .pagina(0)
                .tamano(10)
                .build();

        ClienteResponse response = ClienteResponse.builder()
                .id(1)
                .curp("HELC900510HMCRSN02")
                .build();

        when(clienteService.consultarClientes(any(ClienteConsultaRequest.class)))
                .thenReturn(new PageImpl<>(Collections.singletonList(response)));

        mockMvc.perform(post("/clientes/consultar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value(200))
                .andExpect(jsonPath("$.estatus").value("EXITO"))
                .andExpect(jsonPath("$.data.contenido[0].id").value(1));
    }

    @Test
    @DisplayName("PUT /clientes - Actualización exitosa con Request DTO devuelve 200 OK")
    void actualizarCliente_exitoso() throws Exception {
        ClienteActualizaRequest request = ClienteActualizaRequest.builder()
                .id(1)
                .nombre("Carlos Actualizado")
                .build();

        ClienteResponse response = ClienteResponse.builder()
                .id(1)
                .nombre("Carlos Actualizado")
                .build();

        when(clienteService.actualizarCliente(any(ClienteActualizaRequest.class))).thenReturn(response);

        mockMvc.perform(put("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value(200))
                .andExpect(jsonPath("$.estatus").value("EXITO"))
                .andExpect(jsonPath("$.data.nombre").value("Carlos Actualizado"));
    }

    @Test
    @DisplayName("DELETE /clientes - Baja lógica con Request DTO devuelve 200 OK")
    void desactivarCliente_exitoso() throws Exception {
        ClienteBajaRequest request = ClienteBajaRequest.builder()
                .id(1)
                .build();

        doNothing().when(clienteService).desactivarCliente(1);

        mockMvc.perform(delete("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value(200))
                .andExpect(jsonPath("$.estatus").value("EXITO"))
                .andExpect(jsonPath("$.mensaje").value("Cliente desactivado correctamente (baja lógica)"));
    }

    @Test
    @DisplayName("POST /clientes - Correo duplicado devuelve 409 Conflict manejado por @RestControllerAdvice")
    void registrarCliente_correoDuplicado_devuelve409() throws Exception {
        ClienteRequest request = new ClienteRequest();
        request.setNombre("Carlos");
        request.setApellidoPaterno("Hernández");
        request.setApellidoMaterno("López");
        request.setFechaNacimiento(LocalDate.of(1990, 5, 10));
        request.setPassword("Segura123#");
        request.setCurp("HELC900510HMCRSN02");
        request.setRfc("HELC900510AB1");
        request.setSexo('H');
        request.setIdNacionalidad(1);
        request.setIdEstadoCivil(1);
        request.setCorreoElectronico("duplicado@mail.com");
        request.setLadaMovil(521);
        request.setTelefonoMovil("2468135790");
        request.setIdOcupacion(1);
        request.setIngresoMensual(new BigDecimal("25000.00"));
        request.setCalle("Av. Reforma");
        request.setNumeroExterior("100");
        request.setColonia("Juárez");
        request.setMunicipio("Cuauhtémoc");
        request.setEstado("CDMX");
        request.setCodigoPostal("06600");
        request.setIdPais(1);

        when(clienteService.registrarCliente(any()))
                .thenThrow(new RegistroDuplicadoException(
                        "No fue posible registrar con la información proporcionada.",
                        Map.of("correoElectronico", "El correo ya está asociado a un registro.")));

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value(409))
                .andExpect(jsonPath("$.estatus").value("ERROR"))
                .andExpect(jsonPath("$.errores.correoElectronico").value("El correo ya está asociado a un registro."));
    }

    @Test
    @DisplayName("POST /clientes/verificar-disponibilidad devuelve el estado de correo y teléfono")
    void verificarDisponibilidadRegistro_devuelveEstados() throws Exception {
        ClienteDisponibilidadRequest request = new ClienteDisponibilidadRequest();
        request.setCorreoElectronico("persona@example.com");
        request.setLadaMovil(52);
        request.setTelefonoMovil("5512345678");
        when(clienteService.verificarDisponibilidadRegistro(any()))
                .thenReturn(new ClienteDisponibilidadResponse(false, true));

        mockMvc.perform(post("/clientes/verificar-disponibilidad")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correoDisponible").value(false))
                .andExpect(jsonPath("$.data.telefonoDisponible").value(true));
    }

    @Test
    @DisplayName("PUT /clientes - Cliente inexistente devuelve 404 Not Found")
    void actualizarCliente_inexistente_devuelve404() throws Exception {
        ClienteActualizaRequest request = ClienteActualizaRequest.builder()
                .id(99999)
                .nombre("Inexistente")
                .build();

        when(clienteService.actualizarCliente(any()))
                .thenThrow(new ClienteNoEncontradoException("No se puede actualizar. Cliente no encontrado con ID: 99999"));

        mockMvc.perform(put("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value(404))
                .andExpect(jsonPath("$.estatus").value("ERROR"))
                .andExpect(jsonPath("$.mensaje").value("No se puede actualizar. Cliente no encontrado con ID: 99999"));
    }

    @Test
    @DisplayName("GET /clientes/{id} - Consulta por ID devuelve 200 OK con información descriptiva de país y nacionalidad")
    void consultarPorId_exitoso() throws Exception {
        ClienteResponse response = ClienteResponse.builder()
                .id(1)
                .nombre("Carlos")
                .curp("HELC900510HMCRSN02")
                .idPais(1)
                .pais("México")
                .codigoIsoPais("MEX")
                .ladaPais("52")
                .idNacionalidad(1)
                .nacionalidad("Mexicana")
                .idEstadoCivil(1)
                .estadoCivil("Soltero(a)")
                .idOcupacion(1)
                .ocupacion("Empleado")
                .build();

        when(clienteService.consultarPorId(1)).thenReturn(response);

        mockMvc.perform(get("/clientes/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value(200))
                .andExpect(jsonPath("$.estatus").value("EXITO"))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.idPais").value(1))
                .andExpect(jsonPath("$.data.pais").value("México"))
                .andExpect(jsonPath("$.data.codigoIsoPais").value("MEX"))
                .andExpect(jsonPath("$.data.ladaPais").value("52"))
                .andExpect(jsonPath("$.data.idNacionalidad").value(1))
                .andExpect(jsonPath("$.data.nacionalidad").value("Mexicana"))
                .andExpect(jsonPath("$.data.estadoCivil").value("Soltero(a)"))
                .andExpect(jsonPath("$.data.ocupacion").value("Empleado"));
    }

    @Test
    @DisplayName("GET /clientes/{id} - Cliente inexistente devuelve 404 Not Found")
    void consultarPorId_inexistente() throws Exception {
        when(clienteService.consultarPorId(999))
                .thenThrow(new ClienteNoEncontradoException("Cliente no encontrado con ID: 999"));

        mockMvc.perform(get("/clientes/999")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value(404))
                .andExpect(jsonPath("$.estatus").value("ERROR"))
                .andExpect(jsonPath("$.mensaje").value("Cliente no encontrado con ID: 999"));
    }

    @Test
    @DisplayName("POST /clientes - Lada móvil de 1 dígito es válida")
    void registrarCliente_ladaUnDigito_valida() throws Exception {
        ClienteRequest request = new ClienteRequest();
        request.setNombre("Carlos");
        request.setApellidoPaterno("Hernández");
        request.setApellidoMaterno("López");
        request.setFechaNacimiento(LocalDate.of(1990, 5, 10));
        request.setPassword("Segura123#");
        request.setCurp("HELC900510HMCRSN02");
        request.setRfc("HELC900510AB1");
        request.setSexo('H');
        request.setIdNacionalidad(1);
        request.setIdEstadoCivil(1);
        request.setCorreoElectronico("carlos1@mail.com");
        request.setLadaMovil(1); // 1 dígito numérico (ej. USA/Canadá)
        request.setTelefonoMovil("2468135790");
        request.setIdOcupacion(1);
        request.setIngresoMensual(new BigDecimal("25000.00"));
        request.setCalle("Av. Reforma");
        request.setNumeroExterior("100");
        request.setColonia("Juárez");
        request.setMunicipio("Cuauhtémoc");
        request.setEstado("CDMX");
        request.setCodigoPostal("06600");
        request.setIdPais(1);

        ClienteResponse response = ClienteResponse.builder()
                .id(1)
                .ladaMovil(1)
                .build();

        when(clienteService.registrarCliente(any(ClienteRequest.class))).thenReturn(response);

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value(200))
                .andExpect(jsonPath("$.estatus").value("EXITO"))
                .andExpect(jsonPath("$.data.ladaMovil").value(1));
    }

    @Test
    @DisplayName("POST /clientes - Lada móvil de más de 3 dígitos devuelve 400 Bad Request")
    void registrarCliente_ladaCuatroDigitos_invalida() throws Exception {
        ClienteRequest request = new ClienteRequest();
        request.setNombre("Carlos");
        request.setApellidoPaterno("Hernández");
        request.setApellidoMaterno("López");
        request.setFechaNacimiento(LocalDate.of(1990, 5, 10));
        request.setPassword("Segura123#");
        request.setCurp("HELC900510HMCRSN02");
        request.setRfc("HELC900510AB1");
        request.setSexo('H');
        request.setIdNacionalidad(1);
        request.setIdEstadoCivil(1);
        request.setCorreoElectronico("carlos1@mail.com");
        request.setLadaMovil(1234); // Inválido: más de 3 dígitos
        request.setTelefonoMovil("2468135790");
        request.setIdOcupacion(1);
        request.setIngresoMensual(new BigDecimal("25000.00"));
        request.setCalle("Av. Reforma");
        request.setNumeroExterior("100");
        request.setColonia("Juárez");
        request.setMunicipio("Cuauhtémoc");
        request.setEstado("CDMX");
        request.setCodigoPostal("06600");
        request.setIdPais(1);

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400))
                .andExpect(jsonPath("$.estatus").value("ERROR"))
                .andExpect(jsonPath("$.data.ladaMovil").exists());

        verify(clienteService, never()).registrarCliente(any());
    }

    @Test
    @DisplayName("POST /clientes - País con caracteres no permitidos devuelve 400 Bad Request por regex")
    void registrarCliente_paisInvalido_devuelve400() throws Exception {
        ClienteRequest request = new ClienteRequest();
        request.setNombre("Carlos");
        request.setApellidoPaterno("Hernández");
        request.setApellidoMaterno("López");
        request.setFechaNacimiento(LocalDate.of(1990, 5, 10));
        request.setPassword("Segura123#");
        request.setCurp("HELC900510HMCRSN02");
        request.setRfc("HELC900510AB1");
        request.setSexo('H');
        request.setIdNacionalidad(1);
        request.setIdEstadoCivil(1);
        request.setCorreoElectronico("carlos1@mail.com");
        request.setLadaMovil(52);
        request.setTelefonoMovil("2468135790");
        request.setIdOcupacion(1);
        request.setIngresoMensual(new BigDecimal("25000.00"));
        request.setCalle("Av. Reforma");
        request.setNumeroExterior("100");
        request.setColonia("Juárez");
        request.setMunicipio("Cuauhtémoc");
        request.setEstado("CDMX");
        request.setCodigoPostal("06600");
        request.setIdPais(1);
        request.setPais("Pais123#"); // Inválido por regex

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400))
                .andExpect(jsonPath("$.estatus").value("ERROR"))
                .andExpect(jsonPath("$.data.pais").value("El país solo debe contener letras y espacios"));

        verify(clienteService, never()).registrarCliente(any());
    }

    @Test
    @DisplayName("GET /clientes/mi-perfil retorna perfil del cliente autenticado (200 OK)")
    void obtenerMiPerfil_retorna200() throws Exception {
        ClienteResponse resp = new ClienteResponse();
        resp.setId(1);
        resp.setNombre("Carlos");
        resp.setApellidoPaterno("Hernández");
        resp.setCorreoElectronico("carlos@mail.com");

        when(clienteService.obtenerMiPerfil()).thenReturn(resp);

        mockMvc.perform(get("/clientes/mi-perfil"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value(200))
                .andExpect(jsonPath("$.data.nombre").value("Carlos"))
                .andExpect(jsonPath("$.data.correoElectronico").value("carlos@mail.com"));

        verify(clienteService).obtenerMiPerfil();
    }
}

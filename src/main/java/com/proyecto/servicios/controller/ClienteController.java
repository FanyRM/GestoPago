package com.proyecto.servicios.controller;

import com.proyecto.servicios.model.ClienteActualizaRequest;
import com.proyecto.servicios.model.ClienteBajaRequest;
import com.proyecto.servicios.model.ClienteConsultaRequest;
import com.proyecto.servicios.model.ClienteDisponibilidadRequest;
import com.proyecto.servicios.model.ClienteDisponibilidadResponse;
import com.proyecto.servicios.model.ClienteRequest;
import com.proyecto.servicios.model.ClienteResponse;
import com.proyecto.servicios.model.GenericResponse;
import com.proyecto.servicios.model.PaginaResponse;
import com.proyecto.servicios.exception.ReglaNegocioException;
import com.proyecto.servicios.service.IClienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final IClienteService clienteService;

    @PostMapping
    public ResponseEntity<GenericResponse<ClienteResponse>> registrarCliente(
            @Valid @RequestBody ClienteRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey
    ) {
        String key = idempotencyKey == null ? null : idempotencyKey.trim();
        if (key != null && !key.matches("^[A-Za-z0-9._:-]{1,128}$")) {
            throw new ReglaNegocioException("Idempotency-Key debe tener entre 1 y 128 caracteres válidos.");
        }
        ClienteResponse cliente = key == null
                ? clienteService.registrarCliente(request)
                : clienteService.registrarCliente(request, key);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(GenericResponse.exito(cliente, "Cliente registrado exitosamente"));
    }

    @PostMapping("/verificar-disponibilidad")
    public ResponseEntity<GenericResponse<ClienteDisponibilidadResponse>> verificarDisponibilidadRegistro(
            @Valid @RequestBody ClienteDisponibilidadRequest request
    ) {
        ClienteDisponibilidadResponse disponibilidad =
                clienteService.verificarDisponibilidadRegistro(request);
        return ResponseEntity.ok(
                GenericResponse.exito(disponibilidad, "Disponibilidad verificada"));
    }

    @PostMapping({"/consultar", "/buscar"})
    public ResponseEntity<GenericResponse<PaginaResponse<ClienteResponse>>> consultarClientes(
            @Valid @RequestBody(required = false) ClienteConsultaRequest request
    ) {
        ClienteConsultaRequest consulta = request != null ? request : new ClienteConsultaRequest();
        Page<ClienteResponse> paginaClientes = clienteService.consultarClientes(consulta);
        return ResponseEntity.ok(GenericResponse.exito(PaginaResponse.de(paginaClientes), "Consulta realizada con éxito"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<GenericResponse<ClienteResponse>> consultarPorId(
            @PathVariable Integer id
    ) {
        ClienteResponse cliente = clienteService.consultarPorId(id);
        return ResponseEntity.ok(GenericResponse.exito(cliente, "Cliente consultado con éxito"));
    }

    @GetMapping("/mi-perfil")
    @PreAuthorize("hasRole('CLIENTE')")
    public ResponseEntity<GenericResponse<ClienteResponse>> obtenerMiPerfil() {
        ClienteResponse cliente = clienteService.obtenerMiPerfil();
        return ResponseEntity.ok(GenericResponse.exito(cliente, "Perfil consultado con éxito"));
    }

    @PutMapping
    public ResponseEntity<GenericResponse<ClienteResponse>> actualizarCliente(
            @Valid @RequestBody ClienteActualizaRequest request
    ) {
        ClienteResponse clienteActualizado = clienteService.actualizarCliente(request);
        return ResponseEntity.ok(GenericResponse.exito(clienteActualizado, "Cliente actualizado correctamente"));
    }

    @DeleteMapping
    public ResponseEntity<GenericResponse<Void>> desactivarCliente(
            @Valid @RequestBody ClienteBajaRequest request
    ) {
        clienteService.desactivarCliente(request.getId());
        return ResponseEntity.ok(GenericResponse.exito("Cliente desactivado correctamente (baja lógica)"));
    }
}

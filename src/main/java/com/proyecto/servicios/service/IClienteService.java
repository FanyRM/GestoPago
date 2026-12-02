package com.proyecto.servicios.service;

import com.proyecto.servicios.model.ClienteActualizaRequest;
import com.proyecto.servicios.model.ClienteConsultaRequest;
import com.proyecto.servicios.model.ClienteDisponibilidadRequest;
import com.proyecto.servicios.model.ClienteDisponibilidadResponse;
import com.proyecto.servicios.model.ClienteRequest;
import com.proyecto.servicios.model.ClienteResponse;
import org.springframework.data.domain.Page;

public interface IClienteService {

    ClienteResponse registrarCliente(ClienteRequest request);

    ClienteDisponibilidadResponse verificarDisponibilidadRegistro(ClienteDisponibilidadRequest request);

    default ClienteResponse registrarCliente(ClienteRequest request, String idempotencyKey) {
        return registrarCliente(request);
    }

    Page<ClienteResponse> consultarClientes(ClienteConsultaRequest request);

    ClienteResponse consultarPorId(Integer id);

    ClienteResponse actualizarCliente(ClienteActualizaRequest request);

    void desactivarCliente(Integer id);

    ClienteResponse obtenerMiPerfil();
}

package com.proyecto.servicios.service.Impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.entity.catalogo.CatalogoEstadoCivil;
import com.proyecto.servicios.entity.catalogo.CatalogoOcupacion;
import com.proyecto.servicios.entity.catalogo.CatalogoPais;
import com.proyecto.servicios.entity.sf.Cliente;
import com.proyecto.servicios.entity.sf.Cuenta;
import com.proyecto.servicios.entity.sf.Domicilio;
import com.proyecto.servicios.entity.sf.RegistroIdempotencia;
import com.proyecto.servicios.entity.cuentas.EstatusCuenta;
import com.proyecto.servicios.exception.*;
import com.proyecto.servicios.model.ClienteActualizaRequest;
import com.proyecto.servicios.model.ClienteConsultaRequest;
import com.proyecto.servicios.model.ClienteDisponibilidadRequest;
import com.proyecto.servicios.model.ClienteDisponibilidadResponse;
import com.proyecto.servicios.model.ClienteRequest;
import com.proyecto.servicios.model.ClienteResponse;
import com.proyecto.servicios.repositorys.catalogo.CatalogoEstadoCivilRepository;
import com.proyecto.servicios.repositorys.catalogo.CatalogoOcupacionRepository;
import com.proyecto.servicios.repositorys.catalogo.CatalogoPaisRepository;
import com.proyecto.servicios.repositorys.sf.ClienteRepository;
import com.proyecto.servicios.repositorys.sf.RegistroIdempotenciaRepository;
import com.proyecto.servicios.service.IClienteService;
import com.proyecto.servicios.service.EmailDomainValidator;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClienteServiceImpl implements IClienteService {

    private static final Set<String> ESTADOS_MEXICO = Set.of(
            "aguascalientes", "bajacalifornia", "bajacaliforniasur", "campeche", "chiapas",
            "chihuahua", "ciudaddemexico", "cdmx", "coahuila", "colima", "durango",
            "estadodemexico", "mexico", "guanajuato", "guerrero", "hidalgo", "jalisco",
            "michoacan", "morelos", "nayarit", "nuevoleon", "oaxaca", "puebla", "queretaro",
            "quintanaroo", "sanluispotosi", "sinaloa", "sonora", "tabasco", "tamaulipas",
            "tlaxcala", "veracruz", "yucatan", "zacatecas");

    private final ClienteRepository clienteRepository;
    private final CatalogoPaisRepository paisRepository;
    private final CatalogoEstadoCivilRepository estadoCivilRepository;
    private final CatalogoOcupacionRepository ocupacionRepository;
    private final RegistroIdempotenciaRepository idempotenciaRepository;
    private final ObjectMapper objectMapper;
    private final EmailDomainValidator emailDomainValidator;
    private final com.proyecto.servicios.security.AuthenticatedUserService authenticatedUserService;
    private final com.proyecto.servicios.repositorys.seguridad.UsuarioRepository usuarioRepository;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Value("${app.registration.blocked-email-domains:mailinator.com,10minutemail.com,guerrillamail.com,yopmail.com,tempmail.com}")
    private String dominiosCorreoDesechable;

    @Override
    @Transactional
    public ClienteResponse registrarCliente(ClienteRequest request) {
        return registrarCliente(request, null);
    }

    @Override
    @Transactional
    public ClienteResponse registrarCliente(ClienteRequest request, String idempotencyKey) {
        request.setCorreoElectronico(request.getCorreoElectronico());
        request.setCurp(request.getCurp());
        request.setRfc(request.getRfc());
        String requestHash = idempotencyKey == null ? null : calcularHuellaSolicitud(request);

        if (idempotencyKey != null) {
            Optional<RegistroIdempotencia> registroExistente = idempotenciaRepository.findById(idempotencyKey);
            if (registroExistente.isPresent()) {
                RegistroIdempotencia registro = registroExistente.get();
                if (!MessageDigest.isEqual(
                        registro.getRequestHash().getBytes(StandardCharsets.UTF_8),
                        requestHash.getBytes(StandardCharsets.UTF_8))) {
                    throw new DuplicateResourceException("La Idempotency-Key ya fue utilizada con otros datos.");
                }
                return mapearAResponse(registro.getCliente());
            }
        }

        if (clienteRepository.existsByCurpNormalizada(request.getCurp())) {
            throw duplicado("curp", "La CURP ya está asociada a un registro.");
        }
        if (clienteRepository.existsByRfcNormalizado(request.getRfc())) {
            throw duplicado("rfc", "El RFC ya está asociado a un registro.");
        }
        String correoNorm = request.getCorreoElectronico();
        if (clienteRepository.existsByCorreo(correoNorm)
                || usuarioRepository.existsByCorreo(correoNorm)) {
            throw duplicado("correoElectronico", "El correo ya está asociado a un registro.");
        }
        if (clienteRepository.existsByLadaMovilAndTelefonoMovil(
                request.getLadaMovil(), Long.valueOf(request.getTelefonoMovil()))) {
            throw duplicado("telefonoMovil", "El teléfono móvil ya está asociado a un registro.");
        }
        if (esDominioCorreoDesechable(correoNorm)) {
            throw validacionCampo("correoElectronico", "No se permiten direcciones de correo temporales.");
        }
        emailDomainValidator.validarDominioCorreo(correoNorm);

        CatalogoOcupacion ocupacion = ocupacionRepository.findById(request.getIdOcupacion())
                .orElseThrow(() -> validacionCampo("idOcupacion", "Seleccione una ocupación válida."));
        validarEmpresaSegunOcupacion(request, ocupacion);
        CatalogoPais pais = paisRepository.findById(request.getIdPais())
                .orElseThrow(() -> validacionCampo("idPais", "Seleccione un país válido."));
        validarPaisLadaYEstado(request, pais);
        boolean posibleDuplicadoPersona = clienteRepository.existsByPersona(
                request.getNombre(), request.getSegundoNombre(), request.getApellidoPaterno(),
                request.getApellidoMaterno(), request.getFechaNacimiento());
        boolean discrepanciaRfcCurp = !request.getRfc().regionMatches(0, request.getCurp(), 0, 10);
        boolean requiereRevision = posibleDuplicadoPersona
                || ingresoInusualParaOcupacion(request, ocupacion)
                || discrepanciaRfcCurp
                || !inicialesCurpCoinciden(request);
        validarLadaAlternativa(request);

        Cliente cliente = new Cliente();
        mapearDatosPrincipales(request, cliente, ocupacion);
        cliente.setRequiereRevision(requiereRevision);
        cliente.setActivo(true);

        Cuenta cuenta = new Cuenta();
        cuenta.setNumeroCuenta(generarNumeroCuentaUnico());
        cuenta.setSaldo(BigDecimal.ZERO);
        cuenta.setEstatus(EstatusCuenta.PENDIENTE_REVISION);
        cuenta.setCliente(cliente);
        cliente.setCuenta(cuenta);

        Domicilio domicilio = new Domicilio();
        domicilio.setCalle(request.getCalle());
        domicilio.setNumeroExterior(request.getNumeroExterior());
        domicilio.setNumeroInterior(request.getNumeroInterior());
        domicilio.setColonia(request.getColonia());
        domicilio.setMunicipio(request.getMunicipio());
        domicilio.setEstado(request.getEstado());
        domicilio.setCodigoPostal(request.getCodigoPostal());
        domicilio.setPais(pais);
        domicilio.setCliente(cliente);
        cliente.setDomicilio(domicilio);

        Cliente guardado = clienteRepository.save(cliente);

        com.proyecto.servicios.entity.seguridad.Usuario usuario = new com.proyecto.servicios.entity.seguridad.Usuario();
        usuario.setCliente(guardado);
        usuario.setCorreo(correoNorm);
        usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        usuario.setRol(com.proyecto.servicios.security.AuthenticatedUserService.ROLE_CLIENTE);
        usuario.setActivo(true);
        usuario.setTotpObligatorio(true);
        usuario.setTotpHabilitado(false);
        usuarioRepository.save(usuario);

        if (idempotencyKey != null) {
            RegistroIdempotencia registro = new RegistroIdempotencia();
            registro.setIdempotencyKey(idempotencyKey);
            registro.setRequestHash(requestHash);
            registro.setCliente(guardado);
            registro.setCreadoEn(LocalDateTime.now(ZoneId.systemDefault()));
            idempotenciaRepository.save(registro);
        }

        return mapearAResponse(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteDisponibilidadResponse verificarDisponibilidadRegistro(
            ClienteDisponibilidadRequest request) {
        Boolean correoDisponible = null;
        if (request.getCorreoElectronico() != null
                && !request.getCorreoElectronico().isBlank()) {
            String correo = request.getCorreoElectronico().trim().toLowerCase(Locale.ROOT);
            correoDisponible = !clienteRepository.existsByCorreo(correo)
                    && !usuarioRepository.existsByCorreo(correo);
        }

        Boolean telefonoDisponible = null;
        if (request.getLadaMovil() != null
                && request.getTelefonoMovil() != null
                && !request.getTelefonoMovil().isBlank()) {
            telefonoDisponible = !clienteRepository.existsByLadaMovilAndTelefonoMovil(
                    request.getLadaMovil(),
                    Long.valueOf(request.getTelefonoMovil()));
        }

        return new ClienteDisponibilidadResponse(correoDisponible, telefonoDisponible);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ClienteResponse> consultarClientes(ClienteConsultaRequest request) {
        ClienteConsultaRequest filtro = request != null ? request : new ClienteConsultaRequest();

        // Si se busca explícitamente por ID y no existe en la BD, lanzar excepción específica de negocio (404)
        if (filtro.getId() != null && !clienteRepository.existsById(filtro.getId())) {
            throw new ClienteNoEncontradoException("Cliente no encontrado con ID: " + filtro.getId());
        }

        int pagina = filtro.getPagina() != null ? Math.max(filtro.getPagina(), 0) : 0;
        int tamano = filtro.getTamano() != null ? Math.min(Math.max(filtro.getTamano(), 1), 100) : 10;
        Pageable pageable = PageRequest.of(pagina, tamano, Sort.by("id").descending());

        Specification<Cliente> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            Optional.ofNullable(filtro.getId())
                    .ifPresent(val -> predicates.add(cb.equal(root.get("id"), val)));

            Optional.ofNullable(filtro.getCurp())
                    .filter(val -> !val.trim().isEmpty())
                    .ifPresent(val -> predicates.add(cb.equal(cb.upper(root.get("curp")), val.trim().toUpperCase())));

            Optional.ofNullable(filtro.getRfc())
                    .filter(val -> !val.trim().isEmpty())
                    .ifPresent(val -> predicates.add(cb.equal(cb.upper(root.get("rfc")), val.trim().toUpperCase())));

            Optional.ofNullable(filtro.getCorreoElectronico())
                    .filter(val -> !val.trim().isEmpty())
                    .ifPresent(val -> predicates.add(cb.equal(cb.lower(root.get("correoElectronico")), val.trim().toLowerCase())));

            Optional.ofNullable(filtro.getNombre())
                    .filter(val -> !val.trim().isEmpty())
                    .ifPresent(val -> predicates.add(cb.like(cb.lower(root.get("nombre")), "%" + val.trim().toLowerCase() + "%")));

            Optional.ofNullable(filtro.getApellidoPaterno())
                    .filter(val -> !val.trim().isEmpty())
                    .ifPresent(val -> predicates.add(cb.like(cb.lower(root.get("apellidoPaterno")), "%" + val.trim().toLowerCase() + "%")));

            Optional.ofNullable(filtro.getApellidoMaterno())
                    .filter(val -> !val.trim().isEmpty())
                    .ifPresent(val -> predicates.add(cb.like(cb.lower(root.get("apellidoMaterno")), "%" + val.trim().toLowerCase() + "%")));

            Optional.ofNullable(filtro.getActivo())
                    .ifPresent(val -> predicates.add(cb.equal(root.get("activo"), val)));

            Optional.ofNullable(filtro.getNumeroCuenta())
                    .filter(val -> !val.trim().isEmpty())
                    .ifPresent(val -> predicates.add(cb.equal(cb.upper(root.join("cuenta").get("numeroCuenta")), val.trim().toUpperCase())));

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return clienteRepository.findAll(spec, pageable).map(this::mapearAResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponse consultarPorId(Integer id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ClienteNoEncontradoException("Cliente no encontrado con ID: " + id));
        return mapearAResponse(cliente);
    }

    @Override
    @Transactional
    public ClienteResponse actualizarCliente(ClienteActualizaRequest request) {
        Cliente cliente = clienteRepository.findById(request.getId())
                .orElseThrow(() -> new ClienteNoEncontradoException("No se puede actualizar. Cliente no encontrado con ID: " + request.getId()));

        if (request.getCorreoElectronico() != null && !request.getCorreoElectronico().trim().isEmpty()) {
            String nuevoCorreo = request.getCorreoElectronico().trim();
            if (!nuevoCorreo.equalsIgnoreCase(cliente.getCorreoElectronico())) {
                clienteRepository.findByCorreoElectronico(nuevoCorreo).ifPresent(c -> {
                    throw new CorreoDuplicadoException("Ya existe otro cliente con el correo electrónico: " + nuevoCorreo);
                });
                cliente.setCorreoElectronico(nuevoCorreo);
            }
        }

        // Actualiza únicamente campos permitidos. Campos controlados por el servidor (CURP, RFC, Cuenta, Saldo) NO se modifican.
        actualizarCamposNoNulos(request, cliente);

        Cliente actualizado = clienteRepository.save(cliente);
        return mapearAResponse(actualizado);
    }

    @Override
    @Transactional
    public void desactivarCliente(Integer id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ClienteNoEncontradoException("No se puede desactivar. Cliente no encontrado con ID: " + id));

        cliente.setActivo(false);
        if (cliente.getCuenta() != null) {
            cliente.getCuenta().setEstatus(EstatusCuenta.INACTIVA);
        }
        clienteRepository.save(cliente);
    }

    private void actualizarCamposNoNulos(ClienteActualizaRequest req, Cliente cliente) {
        Optional.ofNullable(req.getNombre()).filter(v -> !v.trim().isEmpty()).ifPresent(cliente::setNombre);
        Optional.ofNullable(req.getSegundoNombre()).filter(v -> !v.trim().isEmpty()).ifPresent(cliente::setSegundoNombre);
        Optional.ofNullable(req.getApellidoPaterno()).filter(v -> !v.trim().isEmpty()).ifPresent(cliente::setApellidoPaterno);
        Optional.ofNullable(req.getApellidoMaterno()).filter(v -> !v.trim().isEmpty()).ifPresent(cliente::setApellidoMaterno);
        Optional.ofNullable(req.getFechaNacimiento()).ifPresent(cliente::setFechaNacimiento);
        Optional.ofNullable(req.getSexo()).ifPresent(cliente::setSexo);
        Optional.ofNullable(req.getLadaMovil()).ifPresent(cliente::setLadaMovil);
        Optional.ofNullable(req.getTelefonoMovil()).filter(v -> !v.trim().isEmpty()).ifPresent(v -> cliente.setTelefonoMovil(Long.valueOf(v.trim())));
        Optional.ofNullable(req.getLadaAlternativo()).ifPresent(cliente::setLadaAlternativo);
        Optional.ofNullable(req.getTelefonoAlternativo()).filter(v -> !v.trim().isEmpty()).ifPresent(v -> cliente.setTelefonoAlternativo(Long.valueOf(v.trim())));
        Optional.ofNullable(req.getEmpresa()).filter(v -> !v.trim().isEmpty()).ifPresent(cliente::setEmpresa);
        Optional.ofNullable(req.getIngresoMensual()).ifPresent(cliente::setIngresoMensual);

        if (req.getIdNacionalidad() != null) {
            CatalogoPais nac = paisRepository.findById(req.getIdNacionalidad())
                    .orElseThrow(() -> new ClienteNegocioException("La nacionalidad especificada no existe con ID: " + req.getIdNacionalidad()));
            cliente.setNacionalidad(nac);
        } else if (req.getNacionalidad() != null && !req.getNacionalidad().trim().isEmpty()) {
            CatalogoPais nac = paisRepository.findByNacionalidadIgnoreCase(req.getNacionalidad().trim())
                    .orElseThrow(() -> new ClienteNegocioException("La nacionalidad especificada no existe: " + req.getNacionalidad()));
            cliente.setNacionalidad(nac);
        }
        if (req.getIdEstadoCivil() != null) {
            CatalogoEstadoCivil edo = estadoCivilRepository.findById(req.getIdEstadoCivil())
                    .orElseThrow(() -> new ClienteNegocioException("El estado civil especificado no existe con ID: " + req.getIdEstadoCivil()));
            cliente.setEstadoCivil(edo);
        }
        if (req.getIdOcupacion() != null) {
            CatalogoOcupacion ocup = ocupacionRepository.findById(req.getIdOcupacion())
                    .orElseThrow(() -> new ClienteNegocioException("La ocupación especificada no existe con ID: " + req.getIdOcupacion()));
            cliente.setOcupacion(ocup);
        }

        if (cliente.getDomicilio() != null) {
            Domicilio d = cliente.getDomicilio();
            Optional.ofNullable(req.getCalle()).filter(v -> !v.trim().isEmpty()).ifPresent(d::setCalle);
            Optional.ofNullable(req.getNumeroExterior()).filter(v -> !v.trim().isEmpty()).ifPresent(d::setNumeroExterior);
            Optional.ofNullable(req.getNumeroInterior()).filter(v -> !v.trim().isEmpty()).ifPresent(d::setNumeroInterior);
            Optional.ofNullable(req.getColonia()).filter(v -> !v.trim().isEmpty()).ifPresent(d::setColonia);
            Optional.ofNullable(req.getMunicipio()).filter(v -> !v.trim().isEmpty()).ifPresent(d::setMunicipio);
            Optional.ofNullable(req.getEstado()).filter(v -> !v.trim().isEmpty()).ifPresent(d::setEstado);
            Optional.ofNullable(req.getCodigoPostal()).filter(v -> !v.trim().isEmpty()).ifPresent(d::setCodigoPostal);
            if (req.getIdPais() != null) {
                CatalogoPais pais = paisRepository.findById(req.getIdPais())
                        .orElseThrow(() -> new ClienteNegocioException("El país especificado no existe con ID: " + req.getIdPais()));
                d.setPais(pais);
            } else if (req.getPais() != null && !req.getPais().trim().isEmpty()) {
                CatalogoPais pais = paisRepository.findByDescripcionIgnoreCase(req.getPais().trim())
                        .orElseThrow(() -> new ClienteNegocioException("El país especificado no existe: " + req.getPais()));
                d.setPais(pais);
            }
        }
    }

    private void mapearDatosPrincipales(ClienteRequest req, Cliente cliente, CatalogoOcupacion ocupacion) {
        cliente.setNombre(req.getNombre());
        cliente.setSegundoNombre(req.getSegundoNombre());
        cliente.setApellidoPaterno(req.getApellidoPaterno());
        cliente.setApellidoMaterno(req.getApellidoMaterno());
        cliente.setFechaNacimiento(req.getFechaNacimiento());
        cliente.setCurp(req.getCurp().trim().toUpperCase());
        cliente.setRfc(req.getRfc().trim().toUpperCase());
        cliente.setSexo(req.getSexo());
        cliente.setCorreoElectronico(req.getCorreoElectronico());
        cliente.setLadaMovil(req.getLadaMovil());
        cliente.setTelefonoMovil(Long.valueOf(req.getTelefonoMovil().trim()));
        cliente.setLadaAlternativo(req.getLadaAlternativo());
        if (req.getTelefonoAlternativo() != null && !req.getTelefonoAlternativo().trim().isEmpty()) {
            cliente.setTelefonoAlternativo(Long.valueOf(req.getTelefonoAlternativo().trim()));
        }
        cliente.setEmpresa(req.getEmpresa());
        cliente.setIngresoMensual(req.getIngresoMensual());

        CatalogoPais nac = null;
        if (req.getIdNacionalidad() != null) {
            nac = paisRepository.findById(req.getIdNacionalidad())
                    .orElseThrow(() -> validacionCampo("idNacionalidad", "Seleccione una nacionalidad válida."));
        } else if (req.getNacionalidad() != null && !req.getNacionalidad().trim().isEmpty()) {
            nac = paisRepository.findByNacionalidadIgnoreCase(req.getNacionalidad().trim())
                    .orElseThrow(() -> new ClienteNegocioException("Nacionalidad no encontrada: " + req.getNacionalidad()));
        }
        if (nac != null) {
            cliente.setNacionalidad(nac);
        }

        CatalogoEstadoCivil edo = estadoCivilRepository.findById(req.getIdEstadoCivil())
                .orElseThrow(() -> validacionCampo("idEstadoCivil", "Seleccione un estado civil válido."));
        cliente.setEstadoCivil(edo);
        cliente.setOcupacion(ocupacion);
    }

    private String generarNumeroCuentaUnico() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }

    private ClienteResponse mapearAResponse(Cliente c) {
        ClienteResponse resp = ClienteResponse.builder()
                .id(c.getId())
                .nombre(c.getNombre())
                .segundoNombre(c.getSegundoNombre())
                .apellidoPaterno(c.getApellidoPaterno())
                .apellidoMaterno(c.getApellidoMaterno())
                .fechaNacimiento(c.getFechaNacimiento())
                .curp(c.getCurp())
                .rfc(c.getRfc())
                .sexo(c.getSexo())
                .correoElectronico(c.getCorreoElectronico())
                .ladaMovil(c.getLadaMovil())
                .telefonoMovil(c.getTelefonoMovil())
                .ladaAlternativo(c.getLadaAlternativo())
                .telefonoAlternativo(c.getTelefonoAlternativo())
                .empresa(c.getEmpresa())
                .ingresoMensual(c.getIngresoMensual())
                .activo(c.getActivo())
                .build();

        if (c.getCuenta() != null) {
            resp.setNumeroCuentaAsignada(c.getCuenta().getNumeroCuenta());
        }
        resp.setRequiereRevision(c.getRequiereRevision());

        if (c.getDomicilio() != null) {
            Domicilio d = c.getDomicilio();
            resp.setCalle(d.getCalle());
            resp.setNumeroExterior(d.getNumeroExterior());
            resp.setNumeroInterior(d.getNumeroInterior());
            resp.setColonia(d.getColonia());
            resp.setMunicipio(d.getMunicipio());
            resp.setEstado(d.getEstado());
            resp.setCodigoPostal(d.getCodigoPostal());
            if (d.getPais() != null) {
                resp.setIdPais(d.getPais().getId());
                resp.setPais(d.getPais().getDescripcion());
                resp.setCodigoIsoPais(d.getPais().getCodigoIso());
                resp.setLadaPais(d.getPais().getLada());
            }
        }

        if (c.getNacionalidad() != null) {
            resp.setIdNacionalidad(c.getNacionalidad().getId());
            resp.setNacionalidad(c.getNacionalidad().getNacionalidad());
            if (resp.getPais() == null) {
                resp.setPais(c.getNacionalidad().getDescripcion());
            }
            if (resp.getCodigoIsoPais() == null) {
                resp.setCodigoIsoPais(c.getNacionalidad().getCodigoIso());
            }
            if (resp.getLadaPais() == null) {
                resp.setLadaPais(c.getNacionalidad().getLada());
            }
        }
        if (c.getEstadoCivil() != null) {
            resp.setIdEstadoCivil(c.getEstadoCivil().getId());
            resp.setEstadoCivil(c.getEstadoCivil().getDescripcion());
        }
        if (c.getOcupacion() != null) {
            resp.setIdOcupacion(c.getOcupacion().getId());
            resp.setOcupacion(c.getOcupacion().getNombre());
        }

        return resp;
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponse obtenerMiPerfil() {
        com.proyecto.servicios.entity.seguridad.Usuario usuario = authenticatedUserService.obtenerUsuarioAutenticadoActivo();
        if (!authenticatedUserService.esCliente(usuario) || usuario.getCliente() == null) {
            throw new org.springframework.security.access.AccessDeniedException("Solo un cliente autenticado puede consultar su propio perfil.");
        }
        return consultarPorId(usuario.getCliente().getId());
    }

    private RegistroDuplicadoException duplicado(String campo, String mensaje) {
        return new RegistroDuplicadoException(
                "No fue posible registrar con la información proporcionada.",
                Map.of(campo, mensaje));
    }

    private RegistroValidacionException validacionCampo(String campo, String mensaje) {
        return new RegistroValidacionException(
                "Hay campos que requieren corrección.",
                Map.of(campo, mensaje));
    }

    private String calcularHuellaSolicitud(ClienteRequest request) {
        try {
            byte[] contenido = objectMapper.writeValueAsBytes(request);
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(contenido);
            return HexFormat.of().formatHex(hash);
        } catch (JsonProcessingException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("No fue posible calcular la huella de idempotencia.", ex);
        }
    }

    private boolean esDominioCorreoDesechable(String correo) {
        int separador = correo.lastIndexOf('@');
        if (separador < 0) {
            return false;
        }
        String dominio = correo.substring(separador + 1).trim().toLowerCase(Locale.ROOT);
        return java.util.Arrays.stream(dominiosCorreoDesechable.split(","))
                .map(valor -> valor.trim().toLowerCase(Locale.ROOT))
                .anyMatch(dominio::equals);
    }

    private void validarEmpresaSegunOcupacion(ClienteRequest request, CatalogoOcupacion ocupacion) {
        String nombreOcupacion = ocupacion.getNombre() == null
                ? ""
                : ocupacion.getNombre().toLowerCase(Locale.ROOT);
        boolean requiereEmpresa = nombreOcupacion.matches(".*(emplead|empres|independiente|comerci|comercio).*");
        if (requiereEmpresa && (request.getEmpresa() == null || request.getEmpresa().isBlank())) {
            throw new RegistroValidacionException(
                    "Hay campos que requieren corrección.",
                    Map.of("empresa", "La empresa es obligatoria para la ocupación seleccionada."));
        }
    }

    private void validarPaisLadaYEstado(ClienteRequest request, CatalogoPais pais) {
        String ladaPais = pais.getLada();
        boolean ladaCoincide = ladaPais != null
                && (ladaPais.equals(String.valueOf(request.getLadaMovil()))
                || "52".equals(ladaPais) && request.getLadaMovil() == 521);
        if (!ladaCoincide) {
            throw new RegistroValidacionException(
                    "Hay campos que requieren corrección.",
                    Map.of("ladaMovil", "La lada móvil debe corresponder al país seleccionado."));
        }

        String paisNormalizado = normalizarTexto(pais.getDescripcion());
        if (paisNormalizado.equals("mexico")) {
            String estadoNormalizado = normalizarTexto(request.getEstado()).replace(" ", "");
            if (!ESTADOS_MEXICO.contains(estadoNormalizado)) {
                throw new RegistroValidacionException(
                        "Hay campos que requieren corrección.",
                        Map.of("estado", "Seleccione una entidad federativa válida de México."));
            }
        }
    }

    private void validarLadaAlternativa(ClienteRequest request) {
        if (request.getLadaAlternativo() == null) {
            return;
        }
        String ladaAlternativa = String.valueOf(request.getLadaAlternativo());
        boolean ladaRegistrada = paisRepository.existsByLadaAndActivoTrue(ladaAlternativa);
        boolean ladaMexicoAnterior = request.getLadaAlternativo() == 521
                && paisRepository.existsByLadaAndActivoTrue("52");
        if (!ladaRegistrada && !ladaMexicoAnterior) {
            throw new RegistroValidacionException(
                    "Hay campos que requieren corrección.",
                    Map.of("ladaAlternativo", "Seleccione una lada incluida en el catálogo."));
        }
    }

    private String normalizarTexto(String texto) {
        return Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", "");
    }

    private boolean ingresoInusualParaOcupacion(ClienteRequest request, CatalogoOcupacion ocupacion) {
        String nombreOcupacion = ocupacion.getNombre() == null
                ? ""
                : ocupacion.getNombre().toLowerCase(Locale.ROOT);
        boolean ocupacionDeRevision = nombreOcupacion.contains("estudiante")
                || nombreOcupacion.contains("hogar");
        return ocupacionDeRevision && request.getIngresoMensual().compareTo(new BigDecimal("50000")) > 0;
    }

    private boolean inicialesCurpCoinciden(ClienteRequest request) {
        String paterno = primeraPalabraSignificativa(request.getApellidoPaterno());
        String materno = primeraPalabraSignificativa(request.getApellidoMaterno());
        String nombre = primeraPalabraSignificativa(request.getNombre());
        String segundoNombre = primeraPalabraSignificativa(request.getSegundoNombre());
        if ((nombre.equals("JOSE") || nombre.equals("MARIA")) && !segundoNombre.isBlank()) {
            nombre = segundoNombre;
        }
        if (paterno.isBlank() || materno.isBlank() || nombre.isBlank()) {
            return true;
        }

        char vocalInterna = 'X';
        for (int i = 1; i < paterno.length(); i++) {
            if ("AEIOU".indexOf(paterno.charAt(i)) >= 0) {
                vocalInterna = paterno.charAt(i);
                break;
            }
        }
        return request.getCurp().charAt(0) == paterno.charAt(0)
                && request.getCurp().charAt(1) == vocalInterna
                && request.getCurp().charAt(2) == materno.charAt(0)
                && request.getCurp().charAt(3) == nombre.charAt(0);
    }

    private String primeraPalabraSignificativa(String texto) {
        if (texto == null || texto.isBlank()) {
            return "";
        }
        Set<String> particulas = Set.of("DA", "DAS", "DE", "DEL", "DER", "DI", "DOS", "DU",
                "LA", "LAS", "LOS", "VAN", "VON", "Y");
        String normalizado = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-ZÑ\\s]", "")
                .trim();
        return java.util.Arrays.stream(normalizado.split("\\s+"))
                .filter(palabra -> !particulas.contains(palabra))
                .findFirst()
                .orElse("");
    }
}

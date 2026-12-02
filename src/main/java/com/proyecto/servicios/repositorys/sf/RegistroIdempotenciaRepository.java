package com.proyecto.servicios.repositorys.sf;

import com.proyecto.servicios.entity.sf.RegistroIdempotencia;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistroIdempotenciaRepository extends JpaRepository<RegistroIdempotencia, String> {
}

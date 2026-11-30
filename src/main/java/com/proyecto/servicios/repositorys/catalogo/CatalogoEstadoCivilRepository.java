package com.proyecto.servicios.repositorys.catalogo;

import com.proyecto.servicios.entity.catalogo.CatalogoEstadoCivil;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CatalogoEstadoCivilRepository extends JpaRepository<CatalogoEstadoCivil, Integer> {
    List<CatalogoEstadoCivil> findByActivoTrue();
}

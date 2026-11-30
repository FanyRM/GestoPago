package com.proyecto.servicios.repositorys.catalogo;

import com.proyecto.servicios.entity.catalogo.CatalogoNacionalidad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CatalogoNacionalidadRepository extends JpaRepository<CatalogoNacionalidad, Integer> {
    List<CatalogoNacionalidad> findByActivoTrue();
}

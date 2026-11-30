package com.proyecto.servicios.repositorys.catalogo;

import com.proyecto.servicios.entity.catalogo.CatalogoSexo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CatalogoSexoRepository extends JpaRepository<CatalogoSexo, Integer> {
    List<CatalogoSexo> findByActivoTrue();
}

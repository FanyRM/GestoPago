package com.proyecto.servicios.repositorys.sf;

import com.proyecto.servicios.entity.sf.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Integer>, JpaSpecificationExecutor<Cliente> {

    Optional<Cliente> findByCurp(String curp);

    Optional<Cliente> findByRfc(String rfc);

    Optional<Cliente> findByCorreoElectronico(String correoElectronico);

    Optional<Cliente> findByRfcAndCurp(String rfc, String curp);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1 FROM clientes
                WHERE UPPER(REGEXP_REPLACE(TRIM(curp), '\\s', '', 'g')) = :curp
            )
            """, nativeQuery = true)
    boolean existsByCurpNormalizada(@Param("curp") String curp);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1 FROM clientes
                WHERE UPPER(REGEXP_REPLACE(TRIM(rfc), '\\s', '', 'g')) = :rfc
            )
            """, nativeQuery = true)
    boolean existsByRfcNormalizado(@Param("rfc") String rfc);

    boolean existsByLadaMovilAndTelefonoMovil(Integer ladaMovil, Long telefonoMovil);

    @Query("""
            SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END
            FROM Cliente c
            WHERE c.fechaNacimiento = :fechaNacimiento
              AND LOWER(TRIM(c.nombre)) = LOWER(TRIM(:nombre))
              AND LOWER(TRIM(c.apellidoPaterno)) = LOWER(TRIM(:apellidoPaterno))
              AND LOWER(TRIM(c.apellidoMaterno)) = LOWER(TRIM(:apellidoMaterno))
              AND ((c.segundoNombre IS NULL AND :segundoNombre IS NULL)
                   OR LOWER(TRIM(c.segundoNombre)) = LOWER(TRIM(:segundoNombre)))
            """)
    boolean existsByPersona(
            @Param("nombre") String nombre,
            @Param("segundoNombre") String segundoNombre,
            @Param("apellidoPaterno") String apellidoPaterno,
            @Param("apellidoMaterno") String apellidoMaterno,
            @Param("fechaNacimiento") java.time.LocalDate fechaNacimiento);

    @Query("SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END FROM Cliente c WHERE LOWER(c.correoElectronico) = LOWER(:correo)")
    boolean existsByCorreo(@Param("correo") String correo);

    @Query("SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END FROM Cliente c WHERE LOWER(c.correoElectronico) = LOWER(:correo) AND CAST(c.id AS long) <> :id")
    boolean existsByCorreoAndIdNot(@Param("correo") String correo, @Param("id") Long id);

    default Optional<Cliente> findById(Long id) {
        return id != null ? findById(id.intValue()) : Optional.empty();
    }
}

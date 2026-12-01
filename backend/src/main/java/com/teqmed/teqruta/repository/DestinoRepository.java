package com.teqmed.teqruta.repository;

import com.teqmed.teqruta.model.DestinoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DestinoRepository extends JpaRepository<DestinoEntity, String> {
    boolean existsByNombreIgnoreCaseAndCiudadIgnoreCase(String nombre, String ciudad);
}

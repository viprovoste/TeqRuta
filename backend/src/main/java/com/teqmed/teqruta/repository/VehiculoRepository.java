package com.teqmed.teqruta.repository;

import com.teqmed.teqruta.model.VehiculoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VehiculoRepository extends JpaRepository<VehiculoEntity, String> {
    Optional<VehiculoEntity> findByPatenteIgnoreCase(String patente);
    boolean existsByPatenteIgnoreCase(String patente);
}

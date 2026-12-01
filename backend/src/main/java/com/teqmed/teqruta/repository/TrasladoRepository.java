package com.teqmed.teqruta.repository;

import com.teqmed.teqruta.model.EstadoAuditoria;
import com.teqmed.teqruta.model.TrasladoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TrasladoRepository extends JpaRepository<TrasladoEntity, String> {
    List<TrasladoEntity> findByTecnicoCorreoIgnoreCaseOrderByIdDesc(String tecnicoCorreo);
    List<TrasladoEntity> findAllByOrderByIdDesc();
    Optional<TrasladoEntity> findFirstByTecnicoCorreoIgnoreCaseAndEstadoAuditoria(String tecnicoCorreo, EstadoAuditoria estado);
    boolean existsByVehiculoPatenteIgnoreCaseAndEstadoAuditoria(String patente, EstadoAuditoria estado);
    boolean existsByDestinoIdAndEstadoAuditoria(String destinoId, EstadoAuditoria estado);
    List<TrasladoEntity> findByVehiculoPatenteIgnoreCase(String patente);
}

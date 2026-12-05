package com.mesatech.solicitudes.repository;

import com.mesatech.solicitudes.model.HistorialEstado;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistorialEstadoRepository extends JpaRepository<HistorialEstado, Long> {
    boolean existsByEventId(String eventId);
}

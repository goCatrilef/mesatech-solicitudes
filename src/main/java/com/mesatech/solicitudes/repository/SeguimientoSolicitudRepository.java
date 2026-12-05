package com.mesatech.solicitudes.repository;

import com.mesatech.solicitudes.model.SeguimientoSolicitud;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeguimientoSolicitudRepository extends JpaRepository<SeguimientoSolicitud, Long> {
    boolean existsByEventId(String eventId);
}

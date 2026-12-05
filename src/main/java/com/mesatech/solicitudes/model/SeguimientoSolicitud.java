package com.mesatech.solicitudes.model;

import jakarta.persistence.*;

import java.time.Instant;

/** Resultado de procesar "solicitud creada": atencion preferente o normal. */
@Entity
@Table(name = "seguimiento_solicitud")
public class SeguimientoSolicitud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 36)
    public String eventId;

    @Column(name = "solicitud_id", nullable = false)
    public Long solicitudId;

    @Column(nullable = false, length = 10)
    public String prioridad;

    /** ATENCION_PREFERENTE o ATENCION_NORMAL */
    @Column(nullable = false, length = 25)
    public String decision;

    @Column(nullable = false, length = 100)
    public String topico;

    @Column(nullable = false)
    public Integer particion;

    @Column(name = "offset_kafka", nullable = false)
    public Long offsetKafka;

    @Column(name = "clave_kafka", length = 100)
    public String claveKafka;

    @Column(name = "fecha_operacion", nullable = false)
    public Instant fechaOperacion;

    @Column(name = "fecha_proceso", nullable = false)
    public Instant fechaProceso;
}

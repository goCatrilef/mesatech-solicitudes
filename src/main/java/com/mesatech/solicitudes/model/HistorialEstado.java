package com.mesatech.solicitudes.model;

import jakarta.persistence.*;

import java.time.Instant;

/** Resultado de procesar "estado cambiado": sale de atencion o continua en seguimiento. */
@Entity
@Table(name = "historial_estado")
public class HistorialEstado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 36)
    public String eventId;

    @Column(name = "solicitud_id", nullable = false)
    public Long solicitudId;

    @Column(name = "estado_anterior", nullable = false, length = 20)
    public String estadoAnterior;

    @Column(name = "estado_nuevo", nullable = false, length = 20)
    public String estadoNuevo;

    /** SALE_DE_ATENCION o CONTINUA_SEGUIMIENTO */
    @Column(nullable = false, length = 25)
    public String resultado;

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

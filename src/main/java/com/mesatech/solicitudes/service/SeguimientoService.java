package com.mesatech.solicitudes.service;

import com.mesatech.solicitudes.kafka.SolicitudEventos.SolicitudCreada;
import com.mesatech.solicitudes.kafka.SolicitudEventos.SolicitudEstadoCambiado;
import com.mesatech.solicitudes.model.HistorialEstado;
import com.mesatech.solicitudes.model.SeguimientoSolicitud;
import com.mesatech.solicitudes.repository.HistorialEstadoRepository;
import com.mesatech.solicitudes.repository.SeguimientoSolicitudRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;

/** Reglas de negocio de los eventos de Solicitudes (escriben en el RDS propio). */
@Service
public class SeguimientoService {

    public static final String ATENCION_PREFERENTE = "ATENCION_PREFERENTE";
    public static final String ATENCION_NORMAL = "ATENCION_NORMAL";
    public static final String SALE_DE_ATENCION = "SALE_DE_ATENCION";
    public static final String CONTINUA_SEGUIMIENTO = "CONTINUA_SEGUIMIENTO";

    private static final Set<String> PRIORIDADES_PREFERENTES = Set.of("ALTA", "CRITICA");
    private static final Set<String> ESTADOS_DE_SALIDA = Set.of("RESUELTA", "CERRADA");

    private final SeguimientoSolicitudRepository seguimientoRepository;
    private final HistorialEstadoRepository historialRepository;
    private final long retardoMs;

    public SeguimientoService(SeguimientoSolicitudRepository seguimientoRepository,
                              HistorialEstadoRepository historialRepository,
                              @Value("${app.kafka.process-delay-ms:0}") long retardoMs) {
        this.seguimientoRepository = seguimientoRepository;
        this.historialRepository = historialRepository;
        this.retardoMs = retardoMs;
    }

    /** Regla 1: prioridad ALTA (o CRITICA) -> atencion preferente; el resto -> atencion normal. Devuelve la decision o null si era duplicado. */
    @Transactional
    public String procesarCreada(SolicitudCreada ev, String topico, int particion, long offset, String key) {
        simularCarga();
        if (seguimientoRepository.existsByEventId(ev.eventId())) {
            return null;
        }
        SeguimientoSolicitud s = new SeguimientoSolicitud();
        s.eventId = ev.eventId();
        s.solicitudId = ev.solicitudId();
        s.prioridad = ev.prioridad();
        s.decision = PRIORIDADES_PREFERENTES.contains(ev.prioridad()) ? ATENCION_PREFERENTE : ATENCION_NORMAL;
        s.topico = topico;
        s.particion = particion;
        s.offsetKafka = offset;
        s.claveKafka = key;
        s.fechaOperacion = ev.fechaOperacion();
        s.fechaProceso = Instant.now();
        seguimientoRepository.save(s);
        return s.decision;
    }

    /** Regla 2: pasar a RESUELTA o CERRADA -> sale de atencion; cualquier otro cambio valido -> continua en seguimiento. */
    @Transactional
    public String procesarEstado(SolicitudEstadoCambiado ev, String topico, int particion, long offset, String key) {
        simularCarga();
        if (historialRepository.existsByEventId(ev.eventId())) {
            return null;
        }
        HistorialEstado h = new HistorialEstado();
        h.eventId = ev.eventId();
        h.solicitudId = ev.solicitudId();
        h.estadoAnterior = ev.estadoAnterior();
        h.estadoNuevo = ev.estadoNuevo();
        h.resultado = ESTADOS_DE_SALIDA.contains(ev.estadoNuevo()) ? SALE_DE_ATENCION : CONTINUA_SEGUIMIENTO;
        h.topico = topico;
        h.particion = particion;
        h.offsetKafka = offset;
        h.claveKafka = key;
        h.fechaOperacion = ev.fechaOperacion();
        h.fechaProceso = Instant.now();
        historialRepository.save(h);
        return h.resultado;
    }

    /** Solo para la prueba de consumer lag: simula un procesamiento lento (KAFKA_PROCESS_DELAY_MS). */
    private void simularCarga() {
        if (retardoMs > 0) {
            try {
                Thread.sleep(retardoMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}

package com.mesatech.solicitudes.kafka;

import org.springframework.kafka.support.KafkaUtils;
import com.mesatech.solicitudes.kafka.SolicitudEventos.SolicitudCreada;
import com.mesatech.solicitudes.kafka.SolicitudEventos.SolicitudEstadoCambiado;
import com.mesatech.solicitudes.service.SeguimientoService;
import jakarta.validation.Valid;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import static com.mesatech.solicitudes.kafka.OperacionLog.campos;

/**
 * Un grupo de consumidores por topico, con la concurrencia configurable (KAFKA_CONCURRENCY, por defecto 3 = una por particion).
 * El DTO llega tipado y @Valid ejecuta la validacion ANTES de la regla: si falla, el service nunca se invoca.
 * Exito se registra DESPUES de guardar en el RDS.
 */
@Component
public class SolicitudListeners {

    private final SeguimientoService service;
    private final OperacionLog operacionLog;

    public SolicitudListeners(SeguimientoService service, OperacionLog operacionLog) {
        this.service = service;
        this.operacionLog = operacionLog;
    }

    @KafkaListener(topics = "${app.kafka.topics.solicitud-creada}", groupId = "${app.kafka.groups.seguimiento}",
            concurrency = "${app.kafka.concurrency:3}", clientIdPrefix = "seguimiento")
    public void alCrearSolicitud(@Valid @Payload SolicitudCreada ev,
                                 @Header(KafkaHeaders.RECEIVED_TOPIC) String topico,
                                 @Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
                                 @Header(KafkaHeaders.OFFSET) long offset,
                                 @Header(KafkaHeaders.RECEIVED_KEY) String key) {
        String decision = service.procesarCreada(ev, topico, particion, offset, key);
        operacionLog.info(campos("evento", "CONSUMO", "grupo", String.valueOf(KafkaUtils.getConsumerGroupId()), "topico", topico,
                "particion", particion, "offset", offset, "key", key, "eventId", ev.eventId(),
                "resultado", decision == null ? "DUPLICADO_IGNORADO" : "PROCESADO", "decision", decision));
    }

    @KafkaListener(topics = "${app.kafka.topics.solicitud-estado}", groupId = "${app.kafka.groups.historial}",
            concurrency = "${app.kafka.concurrency:3}", clientIdPrefix = "historial")
    public void alCambiarEstado(@Valid @Payload SolicitudEstadoCambiado ev,
                                @Header(KafkaHeaders.RECEIVED_TOPIC) String topico,
                                @Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
                                @Header(KafkaHeaders.OFFSET) long offset,
                                @Header(KafkaHeaders.RECEIVED_KEY) String key) {
        String resultado = service.procesarEstado(ev, topico, particion, offset, key);
        operacionLog.info(campos("evento", "CONSUMO", "grupo", String.valueOf(KafkaUtils.getConsumerGroupId()), "topico", topico,
                "particion", particion, "offset", offset, "key", key, "eventId", ev.eventId(),
                "resultado", resultado == null ? "DUPLICADO_IGNORADO" : "PROCESADO", "decision", resultado));
    }
}
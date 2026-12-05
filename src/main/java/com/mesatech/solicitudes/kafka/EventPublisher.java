package com.mesatech.solicitudes.kafka;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static com.mesatech.solicitudes.kafka.OperacionLog.campos;

/**
 * Publica un evento (JSON ya armado) en un topico con una key.
 * Si hay una transaccion de base de datos en curso, el envio se hace DESPUES del commit:
 * el evento solo existe si la operacion de negocio quedo guardada.
 * El productor usa acks=all e idempotencia; el resultado (confirmado o fallo) queda en operacion.log.
 */
@Component
public class EventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OperacionLog operacionLog;
    private final String grupoProductor;

    public EventPublisher(KafkaTemplate<String, String> kafkaTemplate, OperacionLog operacionLog,
                          @Value("${spring.application.name}") String servicio) {
        this.kafkaTemplate = kafkaTemplate;
        this.operacionLog = operacionLog;
        this.grupoProductor = servicio;
    }

    public void publicar(String topico, String key, String eventId, String json) {
        Runnable envio = () -> enviar(topico, key, eventId, json);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envio.run();
                }
            });
        } else {
            envio.run();
        }
    }

    private void enviar(String topico, String key, String eventId, String json) {
        try {
            kafkaTemplate.send(topico, key, json).whenComplete((res, ex) -> {
                if (ex == null) {
                    operacionLog.info(campos("evento", "PRODUCCION", "topico", topico,
                            "particion", res.getRecordMetadata().partition(),
                            "offset", res.getRecordMetadata().offset(),
                            "key", key, "eventId", eventId, "resultado", "ENVIO_CONFIRMADO"));
                } else {
                    operacionLog.error(campos("evento", "PRODUCCION", "topico", topico, "key", key,
                            "eventId", eventId, "resultado", "ENVIO_FALLIDO", "motivo", ex.getMessage()));
                }
            });
        } catch (RuntimeException e) {
            operacionLog.error(campos("evento", "PRODUCCION", "topico", topico, "key", key,
                    "eventId", eventId, "resultado", "ENVIO_FALLIDO", "motivo", e.getMessage()));
        }
    }
}

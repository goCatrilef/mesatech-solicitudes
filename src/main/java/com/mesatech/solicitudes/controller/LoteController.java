package com.mesatech.solicitudes.controller;

import com.mesatech.solicitudes.kafka.EventPublisher;
import com.mesatech.solicitudes.kafka.SolicitudEventos.SolicitudCreada;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Solo para la prueba de carga/consumer lag. NO esta expuesto por el BFF (el BFF deniega cualquier ruta no declarada)
 * y el security group solo permite el puerto del servicio desde el BFF: se invoca con curl desde la propia EC2.
 * Publica eventos SINTETICOS validos "solicitud creada" repartidos entre N entidades (keys).
 */
@RestController
@RequestMapping("/internal/lote")
public class LoteController {

    private final EventPublisher publisher;
    private final String topico;

    public LoteController(EventPublisher publisher, @Value("${app.kafka.topics.solicitud-creada}") String topico) {
        this.publisher = publisher;
        this.topico = topico;
    }

    @PostMapping("/solicitudes-creadas")
    public Map<String, Object> lote(@RequestParam(defaultValue = "300") int n,
                                    @RequestParam(defaultValue = "30") int entidades) {
        String[] prioridades = {"ALTA", "MEDIA", "BAJA", "CRITICA"};
        for (int i = 0; i < n; i++) {
            long solicitudId = 1000L + (i % Math.max(entidades, 1));
            String eventId = UUID.randomUUID().toString();
            SolicitudCreada ev = new SolicitudCreada(eventId, solicitudId, 1L, prioridades[i % prioridades.length], Instant.now());
            publisher.publicar(topico, String.valueOf(solicitudId), eventId, ev.aJson());
        }
        return Map.of("publicados", n, "entidades", entidades, "topico", topico);
    }
}

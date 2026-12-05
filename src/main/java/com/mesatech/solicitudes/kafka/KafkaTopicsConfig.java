package com.mesatech.solicitudes.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Crea (si no existen) los topicos de Solicitudes con exactamente 3 particiones, y sus topicos de rechazo .DLT. */
@Configuration
public class KafkaTopicsConfig {

    private static NewTopic topico(String nombre) {
        return TopicBuilder.name(nombre).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic solicitudCreada(@Value("${app.kafka.topics.solicitud-creada}") String t) { return topico(t); }

    @Bean
    NewTopic solicitudCreadaDlt(@Value("${app.kafka.topics.solicitud-creada}") String t) { return topico(t + ".DLT"); }

    @Bean
    NewTopic solicitudEstado(@Value("${app.kafka.topics.solicitud-estado}") String t) { return topico(t); }

    @Bean
    NewTopic solicitudEstadoDlt(@Value("${app.kafka.topics.solicitud-estado}") String t) { return topico(t + ".DLT"); }
}

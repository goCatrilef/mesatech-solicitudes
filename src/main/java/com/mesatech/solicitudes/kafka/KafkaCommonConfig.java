package com.mesatech.solicitudes.kafka;

import org.springframework.kafka.support.KafkaUtils;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListenerConfigurer;
import org.springframework.kafka.config.KafkaListenerEndpointRegistrar;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.ListenerExecutionFailedException;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.support.converter.StringJacksonJsonMessageConverter;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.util.backoff.FixedBackOff;
import org.springframework.validation.FieldError;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.mesatech.solicitudes.kafka.OperacionLog.campos;

/**
 * Infraestructura comun de los listeners:
 *  - convierte el JSON del mensaje al DTO tipado del listener;
 *  - registra el Validator de Bean Validation para que @Valid funcione en @KafkaListener;
 *  - manejo de errores: datos invalidos -> sin reintento, log con campo y motivo, destino .DLT;
 *    fallos transitorios -> 3 reintentos espaciados 1 s y luego .DLT. El offset avanza, asi el siguiente evento se procesa.
 */
@Configuration
public class KafkaCommonConfig implements KafkaListenerConfigurer {

    private static final Pattern EVENT_ID = Pattern.compile("\"eventId\"\\s*:\\s*\"([^\"]+)\"");

    private final LocalValidatorFactoryBean validator;

    public KafkaCommonConfig(LocalValidatorFactoryBean validator) {
        this.validator = validator;
    }

    @Override
    public void configureKafkaListeners(KafkaListenerEndpointRegistrar registrar) {
        registrar.setValidator(validator);
    }

    @Bean
    public RecordMessageConverter recordMessageConverter() {
        return new StringJacksonJsonMessageConverter();
    }

    @Bean
    public CommonErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template, OperacionLog operacionLog) {
        // Spring Kafka 4 usa por defecto el sufijo "-dlt"; se fija ".DLT" (los topicos se crean con 3 particiones)
        // y la MISMA particion del registro original, para conservar la afinidad por key.
        DeadLetterPublishingRecoverer dlt = new DeadLetterPublishingRecoverer(template,
                (rec, ex) -> new TopicPartition(rec.topic() + ".DLT", rec.partition()));
        ConsumerRecordRecoverer recoverer = (ConsumerRecord<?, ?> rec, Exception ex) -> {
            Throwable causa = (ex instanceof ListenerExecutionFailedException && ex.getCause() != null) ? ex.getCause() : ex;
            String eventId = extraerEventId(rec.value());
            if (causa instanceof MethodArgumentNotValidException invalido) {
                String campo = invalido.getBindingResult().getFieldErrors().stream()
                        .map(FieldError::getField).collect(Collectors.joining(","));
                String motivo = invalido.getBindingResult().getFieldErrors().stream()
                        .map(f -> f.getField() + ": " + f.getDefaultMessage()).collect(Collectors.joining("; "));
                operacionLog.warn(campos("evento", "CONSUMO", "grupo", String.valueOf(KafkaUtils.getConsumerGroupId()), "topico", rec.topic(), "particion", rec.partition(),
                        "offset", rec.offset(), "key", rec.key(), "eventId", eventId,
                        "resultado", "RECHAZADO_VALIDACION", "campo", campo, "motivo", motivo,
                        "destino", rec.topic() + ".DLT"));
            } else {
                operacionLog.error(campos("evento", "CONSUMO", "grupo", String.valueOf(KafkaUtils.getConsumerGroupId()), "topico", rec.topic(), "particion", rec.partition(),
                        "offset", rec.offset(), "key", rec.key(), "eventId", eventId,
                        "resultado", "FALLO_DEFINITIVO", "motivo", String.valueOf(causa.getMessage()),
                        "destino", rec.topic() + ".DLT"));
            }
            dlt.accept(rec, ex);
        };
        // 3 reintentos, 1 s entre cada uno (acotado: evita tormentas de reintentos)
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
        handler.addNotRetryableExceptions(MethodArgumentNotValidException.class);
        return handler;
    }

    private static String extraerEventId(Object value) {
        if (value == null) {
            return null;
        }
        Matcher m = EVENT_ID.matcher(String.valueOf(value));
        return m.find() ? m.group(1) : null;
    }
}
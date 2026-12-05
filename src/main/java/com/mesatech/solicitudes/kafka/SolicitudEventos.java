package com.mesatech.solicitudes.kafka;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

import static com.mesatech.solicitudes.kafka.OperacionLog.esc;

/** Contratos JSON de los eventos de Solicitudes. Se validan en el listener con Bean Validation. */
public final class SolicitudEventos {

    private SolicitudEventos() {
    }

    static final String UUID_REGEX = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$";
    static final String PRIORIDADES = "^(BAJA|MEDIA|ALTA|CRITICA)$";
    static final String ESTADOS = "^(CREADA|ASIGNADA|EN_PROCESO|RESUELTA|CERRADA|CANCELADA)$";

    /** Hecho: se crea una solicitud. Key del evento = solicitudId. */
    public record SolicitudCreada(
            @NotBlank(message = "eventId es obligatorio")
            @Pattern(regexp = UUID_REGEX, message = "eventId debe ser un UUID")
            String eventId,

            @NotNull(message = "solicitudId es obligatorio")
            @Positive(message = "solicitudId debe ser mayor que cero")
            Long solicitudId,

            @NotNull(message = "categoriaId es obligatorio")
            @Positive(message = "categoriaId debe ser mayor que cero")
            Long categoriaId,

            @NotBlank(message = "prioridad es obligatoria")
            @Pattern(regexp = PRIORIDADES, message = "prioridad debe ser BAJA, MEDIA, ALTA o CRITICA")
            String prioridad,

            @NotNull(message = "fechaOperacion es obligatoria")
            Instant fechaOperacion
    ) {
        public String aJson() {
            return "{\"eventId\":\"" + esc(eventId) + "\",\"solicitudId\":" + solicitudId
                    + ",\"categoriaId\":" + categoriaId + ",\"prioridad\":\"" + esc(prioridad)
                    + "\",\"fechaOperacion\":\"" + fechaOperacion + "\"}";
        }
    }

    /** Hecho: una solicitud cambia de estado. Key del evento = solicitudId. */
    public record SolicitudEstadoCambiado(
            @NotBlank(message = "eventId es obligatorio")
            @Pattern(regexp = UUID_REGEX, message = "eventId debe ser un UUID")
            String eventId,

            @NotNull(message = "solicitudId es obligatorio")
            @Positive(message = "solicitudId debe ser mayor que cero")
            Long solicitudId,

            @NotBlank(message = "estadoAnterior es obligatorio")
            @Pattern(regexp = ESTADOS, message = "estadoAnterior debe ser un estado del flujo")
            String estadoAnterior,

            @NotBlank(message = "estadoNuevo es obligatorio")
            @Pattern(regexp = ESTADOS, message = "estadoNuevo debe ser un estado del flujo")
            String estadoNuevo,

            @NotNull(message = "fechaOperacion es obligatoria")
            Instant fechaOperacion
    ) {
        public String aJson() {
            return "{\"eventId\":\"" + esc(eventId) + "\",\"solicitudId\":" + solicitudId
                    + ",\"estadoAnterior\":\"" + esc(estadoAnterior) + "\",\"estadoNuevo\":\"" + esc(estadoNuevo)
                    + "\",\"fechaOperacion\":\"" + fechaOperacion + "\"}";
        }
    }
}

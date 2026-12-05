package com.mesatech.solicitudes.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Escribe UNA linea JSON por registro en el logger "operacion" (archivo operacion.log, ver logback-spring.xml).
 * Nunca recibe tokens, contrasenas ni datos personales: solo ids tecnicos, estados y metadatos de Kafka.
 */
@Component
public class OperacionLog {

    private static final Logger OP = LoggerFactory.getLogger("operacion");

    private final String servicio;

    public OperacionLog(@Value("${spring.application.name}") String servicio) {
        this.servicio = servicio;
    }

    /** Arma el mapa a partir de pares clave, valor (los valores nulos se omiten). */
    public static Map<String, Object> campos(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            if (kv[i + 1] != null) {
                m.put(String.valueOf(kv[i]), kv[i + 1]);
            }
        }
        return m;
    }

    public void info(Map<String, Object> c) { OP.info(linea("INFO", c)); }

    public void warn(Map<String, Object> c) { OP.warn(linea("WARN", c)); }

    public void error(Map<String, Object> c) { OP.error(linea("ERROR", c)); }

    private String linea(String nivel, Map<String, Object> c) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"ts\":\"").append(Instant.now()).append("\",");
        sb.append("\"nivel\":\"").append(nivel).append("\",");
        sb.append("\"servicio\":\"").append(esc(servicio)).append("\"");
        for (Map.Entry<String, Object> e : c.entrySet()) {
            sb.append(",\"").append(esc(e.getKey())).append("\":");
            Object v = e.getValue();
            if (v instanceof Number || v instanceof Boolean) {
                sb.append(v);
            } else {
                sb.append("\"").append(esc(String.valueOf(v))).append("\"");
            }
        }
        return sb.append("}").toString();
    }

    /** Escapa un texto para incluirlo dentro de comillas JSON. */
    public static String esc(String s) {
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '\\' -> sb.append("\\\\");
                case '"' -> sb.append("\\\"");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
                }
            }
        }
        return sb.toString();
    }
}

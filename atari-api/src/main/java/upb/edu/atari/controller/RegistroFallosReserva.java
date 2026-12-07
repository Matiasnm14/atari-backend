package upb.edu.atari.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.stereotype.Component;
import upb.edu.atari.repository.dto.IncidenciaTecnicaRequest;
import upb.edu.atari.service.IncidenciaTecnicaService;
import upb.edu.atari.service.exception.ConflictoCatalogoException;

import java.sql.SQLException;
import java.util.UUID;

@Component
class RegistroFallosReserva {
    static final String OPERACION = "CONFIRMAR_RESERVA";
    static final String CODIGO_ERROR = "GUARDADO_RESERVA_FALLIDO";
    private static final Logger log = LoggerFactory.getLogger(RegistroFallosReserva.class);

    private final IncidenciaTecnicaService incidencias;

    RegistroFallosReserva(IncidenciaTecnicaService incidencias) {
        this.incidencias = incidencias;
    }

    RuntimeException clasificar(RuntimeException fallo) {
        var causa = NestedExceptionUtils.getMostSpecificCause(fallo);
        var estadoSql = causa instanceof SQLException sql ? sql.getSQLState() : null;
        if ("23P01".equals(estadoSql)) {
            return new ConflictoCatalogoException("RESERVA_SOLAPADA", "El horario acaba de ocuparse. Elige otro.");
        }

        var correlacion = UUID.randomUUID();
        var detalle = "tipo=" + fallo.getClass().getSimpleName();
        if (estadoSql != null && estadoSql.matches("[A-Z0-9]{5}")) {
            detalle += " estadoSql=" + estadoSql;
        }
        log.error("codigoCorrelacion={} operacion={} codigoError={} {}", correlacion, OPERACION, CODIGO_ERROR, detalle);
        try {
            // El controlador entra después de que terminó la transacción de la reserva.
            incidencias.crear(new IncidenciaTecnicaRequest(correlacion, null, OPERACION, CODIGO_ERROR, detalle));
        } catch (RuntimeException falloRegistro) {
            log.warn("codigoCorrelacion={} operacion=REGISTRAR_INCIDENCIA codigoError=INCIDENCIA_NO_PERSISTIDA tipo={}",
                    correlacion, falloRegistro.getClass().getSimpleName());
        }
        return new FalloConfirmacion(correlacion);
    }

    static final class FalloConfirmacion extends RuntimeException {
        private final UUID codigoCorrelacion;

        FalloConfirmacion(UUID codigoCorrelacion) {
            super("No se pudo completar la confirmación de la reserva.");
            this.codigoCorrelacion = codigoCorrelacion;
        }

        UUID codigoCorrelacion() {
            return codigoCorrelacion;
        }
    }
}

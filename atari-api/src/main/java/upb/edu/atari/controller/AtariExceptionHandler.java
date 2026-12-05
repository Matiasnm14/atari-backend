package upb.edu.atari.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.sql.SQLException;

@RestControllerAdvice
class AtariExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    ProblemDetail recursoNoEncontrado(RecursoNoEncontradoException error) {
        return problema(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", error.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail violacionDeIntegridad(DataIntegrityViolationException error) {
        if (error.getMostSpecificCause() instanceof SQLException sql && sql.getSQLState() != null) {
            return switch (sql.getSQLState()) {
                case "23503" -> problema(HttpStatus.CONFLICT, "REFERENCIA_INVALIDA",
                        "Una referencia no existe o el recurso todavía tiene registros asociados.");
                case "23505" -> problema(HttpStatus.CONFLICT, "RECURSO_DUPLICADO",
                        "Ya existe un registro con los mismos valores únicos.");
                case "23P01" -> problema(HttpStatus.CONFLICT, "RESERVA_SOLAPADA",
                        "La sala ya tiene una reserva confirmada que se solapa con esa franja.");
                case "23514" -> problema(HttpStatus.UNPROCESSABLE_CONTENT, "DATOS_INCONSISTENTES",
                        "Los datos incumplen una regla de consistencia del recurso.");
                default -> problema(HttpStatus.CONFLICT, "CONFLICTO_DE_INTEGRIDAD",
                        "No se puede guardar el cambio con los datos actuales.");
            };
        }
        return problema(HttpStatus.CONFLICT, "CONFLICTO_DE_INTEGRIDAD",
                "No se puede guardar el cambio con los datos actuales.");
    }

    private ProblemDetail problema(HttpStatus estado, String codigo, String detalle) {
        var problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setProperty("codigo", codigo);
        return problema;
    }
}

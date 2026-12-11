package upb.edu.atari.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;
import upb.edu.atari.service.exception.ConflictoCatalogoException;
import upb.edu.atari.service.exception.EstudianteNoHabilitadoException;
import upb.edu.atari.service.exception.EstudianteSuspendidoException;
import upb.edu.atari.service.exception.FechaNoPermitidaException;
import upb.edu.atari.service.exception.IntervaloCatalogoInvalidoException;
import upb.edu.atari.service.exception.LimiteReservaException;
import upb.edu.atari.service.exception.PoliticaNoVigenteException;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;
import upb.edu.atari.service.exception.ReservasAfectadasException;

import java.sql.SQLException;

@RestControllerAdvice
class AtariExceptionHandler {

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ProblemDetail datosInvalidos() {
        return problema(HttpStatus.BAD_REQUEST, "DATOS_INVALIDOS", "Revisa los campos de la solicitud.");
    }

    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail credencialesInvalidas() {
        return problema(HttpStatus.UNAUTHORIZED, "CREDENCIALES_INVALIDAS", "El código o la credencial no son válidos.");
    }

    @ExceptionHandler(AuthenticationCredentialsNotFoundException.class)
    ProblemDetail sesionNoDisponible() {
        return problema(HttpStatus.UNAUTHORIZED, "SIN_SESION", "Inicia sesión para continuar.");
    }

    @ExceptionHandler(AuthenticationServiceException.class)
    ProblemDetail fuenteNoDisponible() {
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "FUENTE_IDENTIDAD_NO_DISPONIBLE",
                "No se pudo consultar la fuente de identidad. Intenta más tarde.");
    }

    @ExceptionHandler(EstudianteNoHabilitadoException.class)
    ProblemDetail estudianteNoHabilitado(EstudianteNoHabilitadoException error) {
        return problema(HttpStatus.FORBIDDEN, "ESTUDIANTE_NO_HABILITADO", error.getMessage());
    }

    @ExceptionHandler(EstudianteSuspendidoException.class)
    ProblemDetail estudianteSuspendido(EstudianteSuspendidoException error) {
        return problema(HttpStatus.FORBIDDEN, "ESTUDIANTE_SUSPENDIDO", error.getMessage());
    }

    @ExceptionHandler(PoliticaNoVigenteException.class)
    ProblemDetail politicaNoVigente(PoliticaNoVigenteException error) {
        return problema(HttpStatus.CONFLICT, "POLITICA_NO_VIGENTE", error.getMessage());
    }

    @ExceptionHandler(ReservasAfectadasException.class)
    ProblemDetail reservasAfectadas(ReservasAfectadasException error) {
        var problema = problema(HttpStatus.CONFLICT, "RESERVAS_AFECTADAS", error.getMessage());
        problema.setProperty("reservasAfectadas", error.getReservas());
        return problema;
    }

    @ExceptionHandler(ConflictoCatalogoException.class)
    ProblemDetail conflictoCatalogo(ConflictoCatalogoException error) {
        return problema(HttpStatus.CONFLICT, error.getCodigo(), error.getMessage());
    }

    @ExceptionHandler(IntervaloCatalogoInvalidoException.class)
    ProblemDetail intervaloCatalogoInvalido(IntervaloCatalogoInvalidoException error) {
        return problema(HttpStatus.UNPROCESSABLE_CONTENT, "DATOS_INCONSISTENTES", error.getMessage());
    }

    @ExceptionHandler(FechaNoPermitidaException.class)
    ProblemDetail fechaNoPermitida(FechaNoPermitidaException error) {
        return problema(HttpStatus.UNPROCESSABLE_CONTENT, "FECHA_NO_PERMITIDA", error.getMessage());
    }

    @ExceptionHandler(LimiteReservaException.class)
    ProblemDetail limiteReserva(LimiteReservaException error) {
        return problema(HttpStatus.UNPROCESSABLE_CONTENT, error.getCodigo(), error.getMessage());
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    ProblemDetail recursoNoEncontrado(RecursoNoEncontradoException error) {
        return problema(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", error.getMessage());
    }

    @ExceptionHandler(RegistroFallosReserva.FalloConfirmacion.class)
    ProblemDetail falloConfirmacion(RegistroFallosReserva.FalloConfirmacion error) {
        var problema = problema(HttpStatus.INTERNAL_SERVER_ERROR, RegistroFallosReserva.CODIGO_ERROR, error.getMessage());
        problema.setProperty("codigoCorrelacion", error.codigoCorrelacion());
        return problema;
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

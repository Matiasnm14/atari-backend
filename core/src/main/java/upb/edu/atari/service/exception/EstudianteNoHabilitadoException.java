package upb.edu.atari.service.exception;

public class EstudianteNoHabilitadoException extends RuntimeException {
    public EstudianteNoHabilitadoException() {
        super("El estudiante no está habilitado para confirmar reservas.");
    }
}

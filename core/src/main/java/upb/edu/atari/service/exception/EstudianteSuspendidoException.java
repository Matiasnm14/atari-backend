package upb.edu.atari.service.exception;

public class EstudianteSuspendidoException extends RuntimeException {
    public EstudianteSuspendidoException() {
        super("Tu cuenta tiene una suspensión vigente para reservar.");
    }
}

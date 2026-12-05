package upb.edu.atari.service.exception;

public class IntervaloCatalogoInvalidoException extends RuntimeException {
    public IntervaloCatalogoInvalidoException() {
        super("El final del intervalo debe ser posterior al inicio.");
    }
}

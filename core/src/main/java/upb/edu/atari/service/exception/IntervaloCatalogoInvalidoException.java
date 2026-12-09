package upb.edu.atari.service.exception;

public class IntervaloCatalogoInvalidoException extends RuntimeException {
    public IntervaloCatalogoInvalidoException() {
        this("El final del intervalo debe ser posterior al inicio.");
    }

    public IntervaloCatalogoInvalidoException(String mensaje) {
        super(mensaje);
    }
}

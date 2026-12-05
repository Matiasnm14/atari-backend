package upb.edu.atari.service.exception;

public class ConflictoCatalogoException extends RuntimeException {
    private final String codigo;

    public ConflictoCatalogoException(String codigo, String detalle) {
        super(detalle);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}

package upb.edu.atari.service.exception;

public class LimiteReservaException extends RuntimeException {
    private final String codigo;

    public LimiteReservaException(String codigo, String detalle) {
        super(detalle);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}

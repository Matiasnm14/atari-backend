package upb.edu.atari.service.exception;

public class PoliticaNoVigenteException extends RuntimeException {
    public PoliticaNoVigenteException() {
        super("Hace falta una política de reserva vigente para confirmar.");
    }
}

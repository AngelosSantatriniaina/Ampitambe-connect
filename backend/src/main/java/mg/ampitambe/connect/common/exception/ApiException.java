package mg.ampitambe.connect.common.exception;

import org.springframework.http.HttpStatus;

/** Erreur métier prévue : porte un statut HTTP et un code stable que le frontend peut traduire (FR/MG). */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}

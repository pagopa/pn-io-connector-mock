package it.pagopa.pn.ioconnectormock.exception;

import it.pagopa.pn.commons.exceptions.PnRuntimeException;
import org.springframework.http.HttpStatus;

public class PaymentsDataValidationException extends PnRuntimeException {

    public static final String ERROR_CODE_PAYMENTS_DATA_VALIDATION = "PN_IOCONNECTORMOCK_PAYMENTS_DATA_VALIDATION";

    public PaymentsDataValidationException(String message) {
        super(message, message, HttpStatus.BAD_REQUEST.value(),
                ERROR_CODE_PAYMENTS_DATA_VALIDATION, null, message, null);
    }
}

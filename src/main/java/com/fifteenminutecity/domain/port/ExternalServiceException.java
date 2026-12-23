package com.fifteenminutecity.domain.port;

/** An outside service did not give a usable answer */
public class ExternalServiceException extends RuntimeException {

    public ExternalServiceException(String service, Throwable cause) {
        super(service + " did not give a usable answer", cause);
    }
}

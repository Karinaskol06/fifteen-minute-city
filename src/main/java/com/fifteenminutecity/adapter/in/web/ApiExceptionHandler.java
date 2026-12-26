package com.fifteenminutecity.adapter.in.web;

import com.fifteenminutecity.domain.port.ExternalServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Turns errors into {@link ProblemDetail} JSON. The parent class does it for Spring's own errors, like 400 and 404. */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** 502: our app works, but a service behind it does not. The reason goes to the log, not to the user. */
    @ExceptionHandler
    ProblemDetail externalServiceFailed(ExternalServiceException e) {
        log.warn(e.getMessage(), e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, e.getMessage());
    }
}

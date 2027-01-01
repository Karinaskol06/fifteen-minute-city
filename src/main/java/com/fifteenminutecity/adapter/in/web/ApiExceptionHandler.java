package com.fifteenminutecity.adapter.in.web;

import com.fifteenminutecity.application.InvalidRequestException;
import com.fifteenminutecity.domain.port.ExternalServiceException;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.databind.exc.MismatchedInputException;

/** Turns errors into {@link ProblemDetail} JSON. The parent class does it for Spring's own errors, like 400 and 404. */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** 400: the builder refused the values. */
    @ExceptionHandler
    ProblemDetail invalidRequest(InvalidRequestException e) {
        return badRequest(e.problems());
    }

    /** 400 too, but earlier: the JSON has a value that can't be read at all, like "mode": "FLY". */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException e,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        if (e.getCause() instanceof MismatchedInputException wrong && !wrong.getPath().isEmpty()) {
            return handleExceptionInternal(e, badRequest(
                    List.of(describe(wrong))), headers, status, request);
        }
        return super.handleHttpMessageNotReadable(e, headers, status, request);
    }

    private static String describe(MismatchedInputException wrong) {
        String field = wrong.getPath().getFirst().getPropertyName();
        Class<?> type = wrong.getTargetType();
        return type != null && type.isEnum()
                ? field + " can only be one of " + Arrays.toString(type.getEnumConstants())
                : field + " has a value of the wrong type";
    }

    private static ProblemDetail badRequest(List<String> problems) {
        var answer = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Some values are not correct");
        answer.setProperty("problems", problems);
        return answer;
    }

    /** 502: the app works, but a service behind it does not. The reason goes to the log. */
    @ExceptionHandler
    ProblemDetail externalServiceFailed(ExternalServiceException e) {
        log.warn(e.getMessage(), e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, e.getMessage());
    }
}

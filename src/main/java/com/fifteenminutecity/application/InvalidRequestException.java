package com.fifteenminutecity.application;

import java.util.List;

/** The user asked for something we can't do. Holds every problem, so the user can fix them all at once. */
public class InvalidRequestException extends RuntimeException {

    private final List<String> problems;

    InvalidRequestException(List<String> problems) {
        super(String.join("; ", problems));
        this.problems = List.copyOf(problems);
    }

    public List<String> problems() {
        return problems;
    }
}

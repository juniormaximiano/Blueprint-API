package com.juno.blueprint_api.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class AnalysisNotFoundException extends ResponseStatusException {
    public AnalysisNotFoundException() {
        super(HttpStatus.NOT_FOUND, "Analysis not found");
    }
}

package com.puphub.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class NotFoundException extends ResponseStatusException {

    public NotFoundException(String resource) {
        super(HttpStatus.NOT_FOUND, resource + " not found");
    }
}

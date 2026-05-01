package com.finscape.jsontransformer.security.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class RecordNotFoundException extends RuntimeException
{
    private static final long serialVersionUID = 8460906084592322286L;

    public RecordNotFoundException(String exception) {
        super(exception);
    }
}

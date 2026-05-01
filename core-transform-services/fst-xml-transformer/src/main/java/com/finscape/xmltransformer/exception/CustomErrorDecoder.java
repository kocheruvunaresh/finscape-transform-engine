package com.finscape.xmltransformer.exception;

import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static feign.FeignException.errorStatus;

public class CustomErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder errorDecoder = new Default();

    @Override
    public Exception decode(String methodKey, Response response) {

        if (response.status() >= 400 && response.status() <= 499) {
            return new ResponseStatusException(HttpStatus.valueOf(response.status()), response.reason());
        }
        if (response.status() >= 500 && response.status() <= 599) {
           return new ResponseStatusException(HttpStatus.valueOf(response.status()), response.reason());
            // return errorStatus(methodKey, response);
        }
        return errorStatus(methodKey, response);
    }

}

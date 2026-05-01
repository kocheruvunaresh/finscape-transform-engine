package com.finscape.commonlib.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import com.finscape.commonlib.dto.ApiResponseDTO;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(CustomDatabaseAdapterException.class)
    public final ResponseEntity<ApiResponseDTO> manageException(CustomDatabaseAdapterException ex) {
        ApiResponseDTO apiResponseDTO = ApiResponseDTO.builder().message(ex.getMessage()).result(1).build();
        return new ResponseEntity<>(apiResponseDTO, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(RecordNotFoundException.class)
    public final ResponseEntity<ApiResponseDTO> manageException(RecordNotFoundException ex) {
        ApiResponseDTO apiResponseDTO = ApiResponseDTO.builder().message(ex.getMessage()).result(1).build();
        return new ResponseEntity<>(apiResponseDTO, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(Exception.class)
    public final ResponseEntity<ApiResponseDTO> manageException(Exception ex) {
        ApiResponseDTO apiResponseDTO = ApiResponseDTO.builder().message(ex.getMessage()).result(1).build();
        return new ResponseEntity<>(apiResponseDTO, HttpStatus.BAD_REQUEST);
    }
}

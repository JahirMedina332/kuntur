package com.dev.kuntur.exception;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleResourceNotFoundException(ResourceNotFoundException ex) {
        ErrorDetails error = ErrorDetails.builder()
                .timestamp(LocalDateTime.now())
                .message(ex.getMessage())
                .status(HttpStatus.NOT_FOUND.value())
                .error("Not Found")
                .build();
        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDetails> handleValidationException(MethodArgumentNotValidException ex) {
        StringBuilder errors = new StringBuilder();
        ex.getBindingResult().getFieldErrors().forEach(error -> 
            errors.append(error.getField()).append(": ").append(error.getDefaultMessage()).append("; ")
        );
        
        ErrorDetails error = ErrorDetails.builder()
                .timestamp(LocalDateTime.now())
                .message(errors.toString())
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Bad Request (Validation)")
                .build();
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDetails> handleGlobalException(Exception ex) {
        ErrorDetails error = ErrorDetails.builder()
                .timestamp(LocalDateTime.now())
                .message(ex.getMessage())
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error("Internal Server Error")
                .build();
        return new ResponseEntity<>(error, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    public static class ErrorDetails {
        private LocalDateTime timestamp;
        private String message;
        private int status;
        private String error;

        public ErrorDetails() {
        }

        public ErrorDetails(LocalDateTime timestamp, String message, int status, String error) {
            this.timestamp = timestamp;
            this.message = message;
            this.status = status;
            this.error = error;
        }

        public static ErrorDetailsBuilder builder() {
            return new ErrorDetailsBuilder();
        }

        public LocalDateTime getTimestamp() {
            return timestamp;
        }

        public String getMessage() {
            return message;
        }

        public int getStatus() {
            return status;
        }

        public String getError() {
            return error;
        }

        public static class ErrorDetailsBuilder {
            private LocalDateTime timestamp;
            private String message;
            private int status;
            private String error;

            public ErrorDetailsBuilder timestamp(LocalDateTime timestamp) {
                this.timestamp = timestamp;
                return this;
            }

            public ErrorDetailsBuilder message(String message) {
                this.message = message;
                return this;
            }

            public ErrorDetailsBuilder status(int status) {
                this.status = status;
                return this;
            }

            public ErrorDetailsBuilder error(String error) {
                this.error = error;
                return this;
            }

            public ErrorDetails build() {
                return new ErrorDetails(timestamp, message, status, error);
            }
        }
    }
}

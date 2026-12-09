package com.harshsalunke.ecommerce.exception;

/** Custom exceptions, translated to JSON error responses by GlobalExceptionHandler. */
public final class ApiExceptions {

    private ApiExceptions() {
    }

    public static class ResourceNotFoundException extends RuntimeException {
        public ResourceNotFoundException(String message) {
            super(message);
        }
    }

    public static class BadRequestException extends RuntimeException {
        public BadRequestException(String message) {
            super(message);
        }
    }

    public static class DuplicateResourceException extends RuntimeException {
        public DuplicateResourceException(String message) {
            super(message);
        }
    }

    /** Thrown when checkout (or a cart update) asks for more units than inventory holds. */
    public static class InsufficientStockException extends RuntimeException {
        public InsufficientStockException(String message) {
            super(message);
        }
    }

    public static class EmptyCartException extends RuntimeException {
        public EmptyCartException(String message) {
            super(message);
        }
    }

    public static class InvalidOrderStateException extends RuntimeException {
        public InvalidOrderStateException(String message) {
            super(message);
        }
    }
}

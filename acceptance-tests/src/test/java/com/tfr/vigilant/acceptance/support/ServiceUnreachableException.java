package com.tfr.vigilant.acceptance.support;

/** The app did not answer: not running, wrong URL, or too slow. */
public final class ServiceUnreachableException extends RuntimeException {
    public ServiceUnreachableException(String message, Throwable cause) {
        super(message, cause);
    }
}

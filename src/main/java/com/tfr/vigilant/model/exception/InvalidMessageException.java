package com.tfr.vigilant.model.exception;

/** A message the API rejects with 400; the exception's message is the reply's {@code response}. */
public class InvalidMessageException extends Exception {

    public InvalidMessageException(String response) {
        super(response);
    }
}

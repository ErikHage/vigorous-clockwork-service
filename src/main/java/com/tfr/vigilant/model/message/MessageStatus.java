package com.tfr.vigilant.model.message;

/** Where a message is: waiting in the queue, or handled, successfully or not. */
public enum MessageStatus {

    QUEUED,
    PROCESSED,
    FAILED
}

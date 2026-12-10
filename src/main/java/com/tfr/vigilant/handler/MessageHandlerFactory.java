package com.tfr.vigilant.handler;

import com.tfr.vigilant.config.MessageHandlerPriorities;
import com.tfr.vigilant.model.message.MessageType;

import java.util.Arrays;
import java.util.List;

/** The handler for each message type. Every type must have one, so a message never lacks one. */
public class MessageHandlerFactory {

    private final MessageHandlerPriorities handlers;

    /** @throws IllegalStateException naming the types with no handler, so the app does not start */
    public MessageHandlerFactory(MessageHandlerPriorities handlers) {
        List<MessageType> missing = Arrays.stream(MessageType.values())
                .filter(type -> handlers.get(type) == null)
                .toList();
        if (!missing.isEmpty()) {
            throw new IllegalStateException("no message handler for " + missing);
        }
        this.handlers = handlers;
    }

    public MessageHandler getHandler(MessageType messageType) {
        return handlers.get(messageType);
    }
}

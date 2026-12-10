package com.tfr.vigilant.handler;

import com.tfr.vigilant.config.MessageHandlerPriorities;
import com.tfr.vigilant.model.message.MessageType;

public class MessageHandlerFactory {

    private final MessageHandlerPriorities handlers;

    public MessageHandlerFactory(MessageHandlerPriorities handlers) {
        this.handlers = handlers;
    }

    public MessageHandler getHandler(MessageType messageType) {
        return handlers.get(messageType);
    }
}

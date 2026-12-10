package com.tfr.vigilant.handler;

import com.tfr.vigilant.config.MessageHandlerPriorities;
import com.tfr.vigilant.model.message.MessageType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MessageHandlerFactoryTest {

    @Test
    void shouldReturnAppropriateHandlers() {
        MessageHandlerFactory factory = new MessageHandlerFactory(new MessageHandlerPriorities());

        assertInstanceOf(TestHighPriorityMessageHandler.class, factory.getHandler(MessageType.TEST_HP));
        assertInstanceOf(TestLowPriorityMessageHandler.class, factory.getHandler(MessageType.TEST_LP));
        assertInstanceOf(LogMessageHandler.class, factory.getHandler(MessageType.LOG));
    }

    @Test
    void shouldRefuseHandlersThatMissAType() {
        MessageHandlerPriorities handlers = new MessageHandlerPriorities();
        handlers.remove(MessageType.LOG);

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> new MessageHandlerFactory(handlers));
        assertEquals("no message handler for [LOG]", e.getMessage());
    }
}

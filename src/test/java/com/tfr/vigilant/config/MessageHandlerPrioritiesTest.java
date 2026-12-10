package com.tfr.vigilant.config;

import com.tfr.vigilant.handler.LogMessageHandler;
import com.tfr.vigilant.handler.TestHighPriorityMessageHandler;
import com.tfr.vigilant.handler.TestLowPriorityMessageHandler;
import com.tfr.vigilant.model.message.MessageType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class MessageHandlerPrioritiesTest {

    private final MessageHandlerPriorities priorities = new MessageHandlerPriorities();

    @Test
    void shouldMapEveryMessageTypeToAHandler() {
        assertEquals(MessageType.values().length, priorities.size());
    }

    @Test
    void shouldMapEachMessageTypeToItsHandler() {
        assertInstanceOf(TestHighPriorityMessageHandler.class, priorities.get(MessageType.TEST_HP));
        assertInstanceOf(TestLowPriorityMessageHandler.class, priorities.get(MessageType.TEST_LP));
        assertInstanceOf(LogMessageHandler.class, priorities.get(MessageType.LOG));
    }
}

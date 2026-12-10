package com.tfr.vigilant.consumer;

import com.tfr.vigilant.config.MessageHandlerPriorities;
import com.tfr.vigilant.handler.MessageHandler;
import com.tfr.vigilant.handler.MessageHandlerFactory;
import com.tfr.vigilant.model.message.Message;
import com.tfr.vigilant.model.message.MessageStatus;
import com.tfr.vigilant.model.message.MessageType;
import com.tfr.vigilant.queue.MessageQueue;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

public class MessageConsumerTest {

    private final MessageQueue mq = new MessageQueue();
    private final List<String> handled = new ArrayList<>();

    private static Message message(String id, MessageType type) {
        return new Message(id, type, "content", Instant.now());
    }

    /** Every type's handler records the id it handled; ids starting "boom" make it throw. */
    private MessageConsumer consumer() {
        MessageHandler recording = message -> {
            if (message.messageId().startsWith("boom")) {
                throw new IllegalStateException("handler failed");
            }
            handled.add(message.messageType() + ":" + message.messageId());
            return Map.of();
        };
        MessageHandlerPriorities handlers = new MessageHandlerPriorities();
        handlers.replaceAll((type, handler) -> recording);
        return new MessageConsumer(mq, new MessageHandlerFactory(handlers));
    }

    @Test
    public void shouldHandleEveryMessageBeforeReturning() {
        mq.add(message("a", MessageType.LOG));
        mq.add(message("b", MessageType.TEST_LP));
        mq.add(message("c", MessageType.TEST_HP));

        consumer().run();

        assertEquals(List.of("TEST_HP:c", "LOG:a", "TEST_LP:b"), handled);
        assertTrue(mq.isEmpty());
    }

    @Test
    public void shouldReturnWhenNoMessages() {
        consumer().run();

        assertTrue(handled.isEmpty());
    }

    @Test
    public void shouldCarryOnAfterAHandlerThrows() {
        mq.add(message("first", MessageType.LOG));
        mq.add(message("boom", MessageType.LOG));
        mq.add(message("last", MessageType.LOG));

        consumer().run();

        assertEquals(List.of("LOG:first", "LOG:last"), handled);
        assertTrue(mq.isEmpty());
    }

    @Test
    public void shouldMarkEachMessageProcessedOrFailed() {
        mq.add(message("fine", MessageType.LOG));
        mq.add(message("boom", MessageType.LOG));

        consumer().run();

        assertEquals(MessageStatus.PROCESSED, mq.getMessageStatus("fine"));
        assertEquals(MessageStatus.FAILED, mq.getMessageStatus("boom"));
    }

    @Test
    public void shouldForgetExpiredStatusesOnEachRun() {
        MessageQueue expiring = new MessageQueue(Clock.offset(Clock.systemUTC(), Duration.ofHours(-2)), Duration.ofHours(1));
        expiring.add(message("old", MessageType.LOG));
        expiring.poll();
        expiring.markProcessed("old");
        MessageQueue spy = spy(expiring);

        new MessageConsumer(spy, new MessageHandlerFactory(new MessageHandlerPriorities())).run();

        verify(spy).evictExpiredStatuses();
    }

    @Test
    public void shouldPassMessagesToTheRealHandlers() {
        MessageConsumer real = new MessageConsumer(mq, new MessageHandlerFactory(new MessageHandlerPriorities()));
        for (MessageType type : MessageType.values()) {
            mq.add(message("real-" + type, type));
        }

        real.run();

        assertTrue(mq.isEmpty());
    }
}

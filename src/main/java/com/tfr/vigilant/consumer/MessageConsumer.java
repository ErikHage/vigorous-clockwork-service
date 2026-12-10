package com.tfr.vigilant.consumer;

import com.tfr.vigilant.handler.MessageHandlerFactory;
import com.tfr.vigilant.model.message.Message;
import com.tfr.vigilant.queue.MessageQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/** Drains the queue, passing each message to the handler for its type. */
public class MessageConsumer implements Runnable {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private final MessageQueue messageQueue;
    private final MessageHandlerFactory handlers;

    public MessageConsumer(MessageQueue messageQueue, MessageHandlerFactory handlers) {
        this.messageQueue = messageQueue;
        this.handlers = handlers;
    }

    /**
     * Handles one message. A handler that throws fails only its own message: it is logged and not
     * retried, and the rest of the queue is still drained.
     */
    private void consumeMessage() {
        Message message = messageQueue.poll();
        if (message == null) {
            return;
        }
        logger.debug("Consuming message of type [{}], with id [{}]", message.messageType(), message.messageId());

        try {
            Map<String, Object> result = handlers.getHandler(message.messageType()).handle(message);
            messageQueue.markProcessed(message.messageId());
            logger.debug("Handled message [{}]: {}", message.messageId(), result);
        } catch (RuntimeException e) {
            messageQueue.markFailed(message.messageId());
            logger.error("Handler failed for message of type [{}], with id [{}]",
                    message.messageType(), message.messageId(), e);
        }
    }

    @Override
    public void run() {
        logger.info("Invoking message consumer, checking for messages...");
        while (!messageQueue.isEmpty()) {
            consumeMessage();
        }
        messageQueue.evictExpiredStatuses();
        logger.info("Message queue drained, waiting for next consumer invocation");
    }
}

package com.tfr.vigilant.consumer;

import com.tfr.vigilant.model.message.Message;
import com.tfr.vigilant.queue.MessageQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MessageConsumer implements Runnable {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private final MessageQueue messageQueue;

    public MessageConsumer(MessageQueue messageQueue) {
        this.messageQueue = messageQueue;
    }

    private void consumeMessage() {
        Message message = messageQueue.poll();
        logger.debug(String.format("Consuming message of type [%s], with id [%s]",
                message.messageType(), message.messageId()));

        // handle the message
    }

    @Override
    public void run() {
        logger.info("Invoking message consumer, checking for messages...");
        while (!messageQueue.isEmpty()) {
            consumeMessage();
        }
        logger.info("Message queue drained, waiting for next consumer invocation");
    }
}

package com.tfr.vigilant.executor.schedule;

import com.tfr.vigilant.consumer.MessageConsumer;
import com.tfr.vigilant.executor.SturdyScheduler;

import java.util.concurrent.TimeUnit;

/** Runs the message consumer every five seconds, from {@link #start()} until {@link #stop()}. */
public class VigilantScheduler {

    private final MessageConsumer messageConsumer;
    private final SturdyScheduler sturdyScheduler;

    public VigilantScheduler(MessageConsumer messageConsumer, SturdyScheduler sturdyScheduler) {
        this.messageConsumer = messageConsumer;
        this.sturdyScheduler = sturdyScheduler;
    }

    public void start() {
        sturdyScheduler.scheduleWithFixedDelay(messageConsumer, 5, 5, TimeUnit.SECONDS);

        sturdyScheduler.isRunning.set(true);
    }

    public void stop() {
        sturdyScheduler.shutdown();

        sturdyScheduler.isRunning.set(false);
    }
}

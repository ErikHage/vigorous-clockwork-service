package com.tfr.vigilant.executor.schedule;

import com.tfr.vigilant.consumer.MessageConsumer;
import com.tfr.vigilant.executor.SturdyScheduler;
import org.jmock.lib.concurrent.DeterministicScheduler;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class VigilantSchedulerTest {

    private final MessageConsumer messageConsumer = mock(MessageConsumer.class);

    @Test
    void shouldBeRunningOnceStarted() {
        SturdyScheduler sturdyScheduler = new SturdyScheduler("vigilant-scheduler-test", new DeterministicScheduler());

        new VigilantScheduler(messageConsumer, sturdyScheduler).start();

        assertTrue(sturdyScheduler.isRunning.get());
    }

    @Test
    void shouldRunTheConsumerEveryFiveSecondsAfterAFiveSecondDelay() {
        DeterministicScheduler deterministicScheduler = new DeterministicScheduler();
        VigilantScheduler scheduler = new VigilantScheduler(
                messageConsumer,
                new SturdyScheduler("vigilant-scheduler-test", deterministicScheduler));

        scheduler.start();

        deterministicScheduler.tick(4999L, TimeUnit.MILLISECONDS);
        verify(messageConsumer, never()).run();

        deterministicScheduler.tick(1L, TimeUnit.MILLISECONDS);
        verify(messageConsumer, times(1)).run();

        deterministicScheduler.tick(5L, TimeUnit.SECONDS);
        verify(messageConsumer, times(2)).run();
    }

    @Test
    void shouldShutDownTheWrappedExecutorAndStopRunningWhenStopped() {
        ScheduledExecutorService executor = mock(ScheduledExecutorService.class);
        SturdyScheduler sturdyScheduler = new SturdyScheduler("vigilant-scheduler-test", executor);
        VigilantScheduler scheduler = new VigilantScheduler(messageConsumer, sturdyScheduler);
        scheduler.start();

        scheduler.stop();

        verify(executor).shutdown();
        assertFalse(sturdyScheduler.isRunning.get());
    }
}

package com.tfr.vigilant.executor.schedule;

import com.tfr.vigilant.consumer.MessageConsumer;
import com.tfr.vigilant.executor.SturdyScheduler;
import org.jmock.lib.concurrent.DeterministicScheduler;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.context.event.ContextRefreshedEvent;

import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class VigilantSchedulerTest {

    @Mock
    private ContextRefreshedEvent contextRefreshedEvent;

    private final SturdyScheduler sturdyScheduler = new SturdyScheduler(
            "vigilant-scheduler-test",
            Executors.newSingleThreadScheduledExecutor()
    );
    private final VigilantScheduler scheduler = new VigilantScheduler(null, sturdyScheduler);

    @Test
    void shouldStartTheSchedulerOnContextRefreshedEvent() {
        scheduler.onApplicationEvent(contextRefreshedEvent);

        assertTrue(sturdyScheduler.isRunning.get());
    }

    @Test
    void shouldRunTheConsumerEveryFiveSecondsAfterAFiveSecondDelay() {
        DeterministicScheduler deterministicScheduler = new DeterministicScheduler();
        MessageConsumer messageConsumer = mock(MessageConsumer.class);
        VigilantScheduler deterministicVigilantScheduler = new VigilantScheduler(
                messageConsumer,
                new SturdyScheduler("vigilant-scheduler-test", deterministicScheduler));

        deterministicVigilantScheduler.onApplicationEvent(contextRefreshedEvent);

        deterministicScheduler.tick(4999L, TimeUnit.MILLISECONDS);
        verify(messageConsumer, never()).run();

        deterministicScheduler.tick(1L, TimeUnit.MILLISECONDS);
        verify(messageConsumer, times(1)).run();

        deterministicScheduler.tick(5L, TimeUnit.SECONDS);
        verify(messageConsumer, times(2)).run();
    }
}
package com.tfr.vigilant.executor.schedule;

import com.tfr.vigilant.executor.SturdyScheduler;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.context.event.ContextStoppedEvent;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class VigilantDeschedulerTest {

    @Mock
    private ContextStoppedEvent contextStoppedEvent;

    private final SturdyScheduler sturdyScheduler = new SturdyScheduler(
            "vigilant-descheduler-test",
            Executors.newSingleThreadScheduledExecutor()
    );
    private final VigilantDescheduler descheduler = new VigilantDescheduler(sturdyScheduler);

    @Test
    void shouldStopTheSchedulerOnContextRefreshedEvent() {
        sturdyScheduler.isRunning.set(true);

        descheduler.onApplicationEvent(contextStoppedEvent);
        assertFalse(sturdyScheduler.isRunning.get());
    }

    @Test
    void shouldShutDownTheWrappedExecutorOnContextStoppedEvent() {
        ScheduledExecutorService executor = mock(ScheduledExecutorService.class);
        VigilantDescheduler mockedDescheduler = new VigilantDescheduler(
                new SturdyScheduler("vigilant-descheduler-test", executor));

        mockedDescheduler.onApplicationEvent(contextStoppedEvent);

        verify(executor).shutdown();
    }
}
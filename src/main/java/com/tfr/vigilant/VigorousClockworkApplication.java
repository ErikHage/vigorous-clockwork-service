package com.tfr.vigilant;

import com.tfr.vigilant.config.ApplicationConfig;
import com.tfr.vigilant.config.MessageHandlerPriorities;
import com.tfr.vigilant.consumer.MessageConsumer;
import com.tfr.vigilant.controller.MessageController;
import com.tfr.vigilant.executor.SturdyScheduler;
import com.tfr.vigilant.executor.schedule.VigilantScheduler;
import com.tfr.vigilant.handler.MessageHandlerFactory;
import com.tfr.vigilant.queue.MessageQueue;
import com.tfr.vigilant.server.VigilantVerticle;
import com.tfr.vigilant.utils.UuidUtils;
import io.vertx.core.Vertx;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class VigorousClockworkApplication {
    private static final Logger logger = LoggerFactory.getLogger(VigorousClockworkApplication.class);

    public static void main(String[] args) throws Exception {
        logger.debug("Starting application");

        ApplicationConfig config;
        try {
            config = ApplicationConfig.load().requireRealKey();
        } catch (RuntimeException ex) {
            logger.error("Not starting: {}", ex.getMessage());
            System.exit(1);
            return;
        }

        Vertx vertx = Vertx.vertx();
        try {
            vertx.deployVerticle(createVerticle(config))
                    .toCompletionStage().toCompletableFuture().get(30, TimeUnit.SECONDS);
        } catch (Exception ex) {
            logger.error("Error encountered while running application", ex);
            vertx.close();
            throw ex;
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                vertx.close().toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS);
                logger.info("Stopped");
            } catch (Exception ex) {
                logger.error("Error encountered while stopping application", ex);
            }
        }, "vigilant-shutdown"));
    }

    /** Builds the application's objects and the verticle that runs them. */
    public static VigilantVerticle createVerticle(ApplicationConfig config) {
        MessageQueue messageQueue = new MessageQueue(Clock.systemUTC(), config.statusRetention(),
                config.queueCapacity());
        UuidUtils uuidUtils = new UuidUtils();

        SturdyScheduler sturdyScheduler = new SturdyScheduler(
                "vigilant-scheduler",
                Executors.newSingleThreadScheduledExecutor());
        MessageHandlerFactory handlers = new MessageHandlerFactory(new MessageHandlerPriorities());
        VigilantScheduler vigilantScheduler = new VigilantScheduler(
                new MessageConsumer(messageQueue, handlers), sturdyScheduler);

        MessageController messageController = new MessageController(messageQueue, uuidUtils, config.api());

        return new VigilantVerticle(config.port(), config.contextPath(), messageController, vigilantScheduler);
    }
}

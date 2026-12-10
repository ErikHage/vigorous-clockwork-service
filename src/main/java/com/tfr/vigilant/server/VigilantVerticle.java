package com.tfr.vigilant.server;

import com.tfr.vigilant.controller.MessageController;
import com.tfr.vigilant.executor.schedule.VigilantScheduler;
import io.vertx.core.Future;
import io.vertx.core.VerticleBase;
import io.vertx.core.http.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Serves the HTTP API and runs the message consumer: the scheduler starts once the server is
 * listening and is shut down when the verticle is undeployed (including on {@code vertx.close()}).
 */
public class VigilantVerticle extends VerticleBase {
    private static final Logger logger = LoggerFactory.getLogger(VigilantVerticle.class);

    private final int port;
    private final String contextPath;
    private final MessageController messageController;
    private final VigilantScheduler vigilantScheduler;

    private HttpServer server;

    public VigilantVerticle(int port, String contextPath, MessageController messageController,
                            VigilantScheduler vigilantScheduler) {
        this.port = port;
        this.contextPath = contextPath;
        this.messageController = messageController;
        this.vigilantScheduler = vigilantScheduler;
    }

    @Override
    public Future<?> start() {
        return vertx.createHttpServer()
                .requestHandler(RouterFactory.create(vertx, contextPath, messageController))
                .listen(port)
                .onSuccess(listening -> {
                    server = listening;
                    vigilantScheduler.start();
                    logger.debug("Listening on port {} under '{}'", listening.actualPort(), contextPath);
                });
    }

    @Override
    public Future<?> stop() {
        vigilantScheduler.stop();
        return server == null ? Future.succeededFuture() : server.close();
    }

    /** The port the server listens on; useful when it was started on port 0. */
    public int actualPort() {
        return server.actualPort();
    }
}

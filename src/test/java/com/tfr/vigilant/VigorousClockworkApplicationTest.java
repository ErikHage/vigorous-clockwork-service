package com.tfr.vigilant;

import com.tfr.vigilant.config.ApplicationConfig;
import com.tfr.vigilant.config.VigilantApiProperties;
import com.tfr.vigilant.server.VigilantVerticle;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.ext.web.client.HttpResponse;
import io.vertx.ext.web.client.WebClient;
import io.vertx.junit5.VertxExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(VertxExtension.class)
public class VigorousClockworkApplicationTest {

    private static ApplicationConfig config() {
        VigilantApiProperties api = new VigilantApiProperties();
        api.setKey("a-key");
        api.setAllowedServices("service1");
        return new ApplicationConfig(0, "/vigilant", api, Duration.ofHours(1), 10_000);
    }

    @Test
    public void shouldServeTheApiUnderTheContextPathOnceDeployed(Vertx vertx) throws Exception {
        VigilantVerticle verticle = VigorousClockworkApplication.createVerticle(config());
        await(vertx.deployVerticle(verticle));

        HttpResponse<Buffer> response = await(WebClient.create(vertx)
                .post(verticle.actualPort(), "localhost", "/vigilant/messages/enqueue")
                .putHeader("Content-Type", "application/json")
                .putHeader("vigilant-service", "service1")
                .putHeader("vigilant-key", "a-key")
                .sendBuffer(Buffer.buffer("{\"type\":\"LOG\",\"content\":\"hello\"}")));

        assertEquals(202, response.statusCode());
    }

    @Test
    public void shouldNotServeTheApiOutsideTheContextPath(Vertx vertx) throws Exception {
        VigilantVerticle verticle = VigorousClockworkApplication.createVerticle(config());
        await(vertx.deployVerticle(verticle));

        HttpResponse<Buffer> response = await(WebClient.create(vertx)
                .post(verticle.actualPort(), "localhost", "/messages/enqueue")
                .putHeader("Content-Type", "application/json")
                .sendBuffer(Buffer.buffer("{\"type\":\"LOG\"}")));

        assertEquals(404, response.statusCode());
    }

    @Test
    public void shouldStopServingOnceUndeployed(Vertx vertx) throws Exception {
        VigilantVerticle verticle = VigorousClockworkApplication.createVerticle(config());
        String deploymentId = await(vertx.deployVerticle(verticle));
        int port = verticle.actualPort();

        await(vertx.undeploy(deploymentId));

        assertThrows(Exception.class, () -> await(WebClient.create(vertx)
                .post(port, "localhost", "/vigilant/messages/enqueue")
                .sendBuffer(Buffer.buffer("{}"))));
    }

    private static <T> T await(Future<T> future) throws Exception {
        return future.toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS);
    }
}

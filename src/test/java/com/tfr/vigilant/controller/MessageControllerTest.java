package com.tfr.vigilant.controller;

import com.tfr.vigilant.config.VigilantApiProperties;
import com.tfr.vigilant.model.message.Message;
import com.tfr.vigilant.model.message.MessageStatus;
import com.tfr.vigilant.model.message.MessageType;
import com.tfr.vigilant.queue.MessageQueue;
import com.tfr.vigilant.server.RouterFactory;
import com.tfr.vigilant.utils.Constants;
import com.tfr.vigilant.utils.UuidUtils;
import io.vertx.core.MultiMap;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpServer;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.HttpResponse;
import io.vertx.ext.web.client.WebClient;
import io.vertx.junit5.VertxExtension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(VertxExtension.class)
public class MessageControllerTest {

    private final MessageQueue messageQueue = mock(MessageQueue.class);
    private final UuidUtils uuidUtils = mock(UuidUtils.class);

    private final String testId = "some-test-id";

    private HttpServer server;
    private WebClient client;

    @BeforeEach
    public void setUp(Vertx vertx) throws Exception {
        VigilantApiProperties apiProperties = new VigilantApiProperties();
        apiProperties.setKey("replaceme");
        apiProperties.setAllowedServices("service1,service2");
        MessageController controller = new MessageController(messageQueue, uuidUtils, apiProperties);

        server = await(vertx.createHttpServer()
                .requestHandler(RouterFactory.create(vertx, "", controller))
                .listen(0));
        client = WebClient.create(vertx);

        when(uuidUtils.getUuid()).thenReturn(testId);
        when(messageQueue.offer(any(Message.class))).thenReturn(true);
    }

    @AfterEach
    public void tearDown() {
        client.close();
    }

    @Test
    public void testAcceptMessage_GivenValidMessage_Expect202() throws Exception {
        String requestBody = "{\"type\":\"TEST_HP\",\"content\":\"Some content here\"}";

        HttpResponse<Buffer> response = post(requestBody, credentials("service1", "replaceme"));

        assertEquals(202, response.statusCode());
        assertEquals(Constants.APPLICATION_JSON, response.getHeader("Content-Type"));
        assertEquals(testId, json(response).getString("messageId"));
        assertEquals("message received and queued", json(response).getString("response"));

        verify(messageQueue, times(1)).offer(any(Message.class));
        verifyNoMoreInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenInvalidType_Expect400() throws Exception {
        String requestBody = "{\"type\":\"INVALID_TYPE\",\"content\":\"Some content here\"}";

        HttpResponse<Buffer> response = post(requestBody, credentials("service1", "replaceme"));

        assertEquals(400, response.statusCode());
        assertEquals(Constants.APPLICATION_JSON, response.getHeader("Content-Type"));
        assertEquals("NA", json(response).getString("messageId"));
        assertEquals("Invalid message type provided", json(response).getString("response"));

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenInternalServerError_Expect500() throws Exception {
        String requestBody = "{\"type\":\"TEST_HP\",\"content\":\"Some content here\"}";
        RuntimeException expectedException = new RuntimeException("test message");

        doThrow(expectedException).when(messageQueue).offer(any(Message.class));

        HttpResponse<Buffer> response = post(requestBody, credentials("service1", "replaceme"));

        assertEquals(500, response.statusCode());
        assertEquals(Constants.APPLICATION_JSON, response.getHeader("Content-Type"));
        assertEquals("NA", json(response).getString("messageId"));
        // The exception's message stays in the server log.
        assertEquals("Unexpected error", json(response).getString("response"));

        verify(messageQueue, times(1)).offer(any(Message.class));
        verifyNoMoreInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenNoAuthKeyHeader_Expect401() throws Exception {
        String requestBody = "{\"type\":\"TEST_HP\",\"content\":\"Some content here\"}";

        HttpResponse<Buffer> response = post(requestBody, MultiMap.caseInsensitiveMultiMap()
                .add("vigilant-service", "service1"));

        assertEquals(401, response.statusCode());
        assertEquals(Constants.APPLICATION_JSON, response.getHeader("Content-Type"));
        assertEquals("NA", json(response).getString("messageId"));
        assertEquals("Request Unauthorized", json(response).getString("response"));

        verifyNoMoreInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenValidMessage_ExpectQueuedMessageCarriesRequest() throws Exception {
        String requestBody = "{\"type\":\"LOG\",\"content\":\"Some content here\"}";
        ArgumentCaptor<Message> queued = ArgumentCaptor.forClass(Message.class);

        HttpResponse<Buffer> response = post(requestBody, credentials("service2", "replaceme"));

        assertEquals(202, response.statusCode());
        verify(messageQueue).offer(queued.capture());
        assertEquals(testId, queued.getValue().messageId());
        assertEquals(MessageType.LOG, queued.getValue().messageType());
        assertEquals("Some content here", queued.getValue().content());
        assertNotNull(queued.getValue().receivedAt());
    }

    @Test
    public void testAcceptMessage_GivenLowerCaseType_Expect400() throws Exception {
        String requestBody = "{\"type\":\"test_hp\",\"content\":\"Some content here\"}";

        HttpResponse<Buffer> response = post(requestBody, credentials("service1", "replaceme"));

        assertEquals(400, response.statusCode());
        assertEquals("NA", json(response).getString("messageId"));
        assertEquals("Invalid message type provided", json(response).getString("response"));

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenNoType_Expect400() throws Exception {
        for (String requestBody : new String[] {
                "{\"content\":\"Some content here\"}",
                "{\"type\":null,\"content\":\"Some content here\"}",
                "{}"}) {
            HttpResponse<Buffer> response = post(requestBody, credentials("service1", "replaceme"));

            assertEquals(400, response.statusCode(), requestBody);
            assertEquals("NA", json(response).getString("messageId"));
            assertEquals("Invalid message type provided", json(response).getString("response"));
        }

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenNoContent_Expect400() throws Exception {
        for (String requestBody : new String[] {
                "{\"type\":\"LOG\"}",
                "{\"type\":\"LOG\",\"content\":null}"}) {
            HttpResponse<Buffer> response = post(requestBody, credentials("service1", "replaceme"));

            assertEquals(400, response.statusCode(), requestBody);
            assertEquals("NA", json(response).getString("messageId"));
            assertEquals("Message content is required", json(response).getString("response"));
        }

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenEmptyContent_Expect202() throws Exception {
        HttpResponse<Buffer> response = post("{\"type\":\"LOG\",\"content\":\"\"}",
                credentials("service1", "replaceme"));

        assertEquals(202, response.statusCode());
        verify(messageQueue).offer(any(Message.class));
    }

    @Test
    public void testAcceptMessage_GivenNoContentAndUnknownType_ExpectTheTypeReported() throws Exception {
        HttpResponse<Buffer> response = post("{\"type\":\"NOPE\"}", credentials("service1", "replaceme"));

        assertEquals(400, response.statusCode());
        assertEquals("Invalid message type provided", json(response).getString("response"));
    }

    @Test
    public void testAcceptMessage_GivenNoContentAndBadCredentials_Expect401() throws Exception {
        HttpResponse<Buffer> response = post("{\"type\":\"LOG\"}", credentials("service1", "not-the-key"));

        assertEquals(401, response.statusCode());
    }

    @Test
    public void testAcceptMessage_GivenNumericType_Expect400() throws Exception {
        String requestBody = "{\"type\":5,\"content\":\"Some content here\"}";

        HttpResponse<Buffer> response = post(requestBody, credentials("service1", "replaceme"));

        assertEquals(400, response.statusCode());
        assertEquals("Invalid message type provided", json(response).getString("response"));

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenWrongKey_Expect401() throws Exception {
        String requestBody = "{\"type\":\"TEST_HP\",\"content\":\"Some content here\"}";

        HttpResponse<Buffer> response = post(requestBody, credentials("service1", "not-the-key"));

        assertEquals(401, response.statusCode());
        assertEquals("NA", json(response).getString("messageId"));
        assertEquals("Request Unauthorized", json(response).getString("response"));

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenKeyThatIsOnlyNearlyRight_Expect401() throws Exception {
        String requestBody = "{\"type\":\"TEST_HP\",\"content\":\"Some content here\"}";

        for (String nearMiss : new String[] {"replace", "replacemeX", "REPLACEME", "replacem3"}) {
            HttpResponse<Buffer> response = post(requestBody, credentials("service1", nearMiss));
            assertEquals(401, response.statusCode(), "key '" + nearMiss + "'");
        }

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_DoesNotWriteTheKeyToStandardOut() throws Exception {
        String requestBody = "{\"type\":\"TEST_HP\",\"content\":\"Some content here\"}";
        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
        try {
            post(requestBody, credentials("service1", "replaceme"));
            post(requestBody, credentials("service1", "not-the-key"));
        } finally {
            System.setOut(original);
        }

        assertFalse(captured.toString(StandardCharsets.UTF_8).contains("replaceme"),
                "standard out contained the API key:\n" + captured.toString(StandardCharsets.UTF_8));
    }

    @Test
    public void testAcceptMessage_GivenUnknownService_Expect401() throws Exception {
        String requestBody = "{\"type\":\"TEST_HP\",\"content\":\"Some content here\"}";

        HttpResponse<Buffer> response = post(requestBody, credentials("service3", "replaceme"));

        assertEquals(401, response.statusCode());
        assertEquals("NA", json(response).getString("messageId"));
        assertEquals("Request Unauthorized", json(response).getString("response"));

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenNoAuthServiceHeader_Expect401() throws Exception {
        String requestBody = "{\"type\":\"TEST_HP\",\"content\":\"Some content here\"}";

        HttpResponse<Buffer> response = post(requestBody, MultiMap.caseInsensitiveMultiMap()
                .add("vigilant-key", "replaceme"));

        assertEquals(401, response.statusCode());
        assertEquals(Constants.APPLICATION_JSON, response.getHeader("Content-Type"));
        assertEquals("NA", json(response).getString("messageId"));
        assertEquals("Request Unauthorized", json(response).getString("response"));

        verifyNoMoreInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenBodyNotJson_Expect400BeforeCredentials() throws Exception {
        HttpResponse<Buffer> response = post("{\"type", MultiMap.caseInsensitiveMultiMap());

        assertEquals(400, response.statusCode());
        assertEquals(400, json(response).getInteger("status"));
        assertEquals("Bad Request", json(response).getString("error"));
        assertEquals("/messages/enqueue", json(response).getString("path"));

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenArrayBody_Expect400() throws Exception {
        HttpResponse<Buffer> response = post("[1]", credentials("service1", "replaceme"));

        assertEquals(400, response.statusCode());
        assertEquals("Bad Request", json(response).getString("error"));

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenTextPlain_Expect415() throws Exception {
        HttpResponse<Buffer> response = await(client.post(server.actualPort(), "localhost", "/messages/enqueue")
                .putHeaders(credentials("service1", "replaceme"))
                .putHeader("Content-Type", "text/plain")
                .sendBuffer(Buffer.buffer("{\"type\":\"LOG\"}")));

        assertEquals(415, response.statusCode());
        assertEquals("Unsupported Media Type", json(response).getString("error"));

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenAcceptXml_Expect406() throws Exception {
        HttpResponse<Buffer> response = await(client.post(server.actualPort(), "localhost", "/messages/enqueue")
                .putHeaders(credentials("service1", "replaceme"))
                .putHeader("Content-Type", Constants.APPLICATION_JSON)
                .putHeader("Accept", "application/xml")
                .sendBuffer(Buffer.buffer("{\"type\":\"LOG\"}")));

        assertEquals(406, response.statusCode());

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenGet_Expect405() throws Exception {
        HttpResponse<Buffer> response = await(client.get(server.actualPort(), "localhost", "/messages/enqueue")
                .putHeaders(credentials("service1", "replaceme"))
                .send());

        assertEquals(405, response.statusCode());
        assertEquals("Method Not Allowed", json(response).getString("error"));
    }

    @Test
    public void testAcceptMessage_GivenTrailingSlash_Expect404() throws Exception {
        HttpResponse<Buffer> response = await(client.post(server.actualPort(), "localhost", "/messages/enqueue/")
                .putHeaders(credentials("service1", "replaceme"))
                .putHeader("Content-Type", Constants.APPLICATION_JSON)
                .sendBuffer(Buffer.buffer("{\"type\":\"LOG\"}")));

        assertEquals(404, response.statusCode());
        assertEquals("Not Found", json(response).getString("error"));

        verifyNoInteractions(messageQueue);
    }

    @Test
    public void testAcceptMessage_GivenFullQueue_Expect503WithRetryAfter() throws Exception {
        when(messageQueue.offer(any(Message.class))).thenReturn(false);

        HttpResponse<Buffer> response = post("{\"type\":\"LOG\",\"content\":\"c\"}", credentials("service1", "replaceme"));

        assertEquals(503, response.statusCode());
        assertEquals("5", response.getHeader("Retry-After"));
        assertEquals(Constants.APPLICATION_JSON, response.getHeader("Content-Type"));
        assertEquals("NA", json(response).getString("messageId"));
        assertEquals("Queue full, try again later", json(response).getString("response"));
    }

    @Test
    public void testAcceptMessage_GivenFullQueue_ExpectEarlierChecksFirst() throws Exception {
        when(messageQueue.offer(any(Message.class))).thenReturn(false);

        assertEquals(401, post("{\"type\":\"LOG\",\"content\":\"c\"}", credentials("service1", "wrong")).statusCode());
        assertEquals(400, post("{\"type\":\"NOPE\",\"content\":\"c\"}", credentials("service1", "replaceme")).statusCode());
        assertEquals(400, post("{\"type\":\"LOG\"}", credentials("service1", "replaceme")).statusCode());
        verify(messageQueue, never()).offer(any(Message.class));
    }

    @Test
    public void testGetStatus_GivenKnownMessage_Expect200WithStatus() throws Exception {
        when(messageQueue.getMessageStatus("abc")).thenReturn(MessageStatus.PROCESSED);

        HttpResponse<Buffer> response = get("/messages/abc", credentials("service1", "replaceme"));

        assertEquals(200, response.statusCode());
        assertEquals(Constants.APPLICATION_JSON, response.getHeader("Content-Type"));
        assertEquals("abc", json(response).getString("messageId"));
        assertEquals("PROCESSED", json(response).getString("status"));
    }

    @Test
    public void testGetStatus_GivenUnknownMessage_Expect404() throws Exception {
        HttpResponse<Buffer> response = get("/messages/nope", credentials("service1", "replaceme"));

        assertEquals(404, response.statusCode());
        assertEquals("nope", json(response).getString("messageId"));
        assertEquals("Message not found", json(response).getString("response"));
    }

    @Test
    public void testGetStatus_GivenBadCredentials_Expect401EvenForAKnownMessage() throws Exception {
        when(messageQueue.getMessageStatus("abc")).thenReturn(MessageStatus.QUEUED);

        for (MultiMap headers : new MultiMap[] {
                credentials("service1", "not-the-key"),
                credentials("service3", "replaceme"),
                MultiMap.caseInsensitiveMultiMap()}) {
            HttpResponse<Buffer> response = get("/messages/abc", headers);

            assertEquals(401, response.statusCode());
            assertEquals("NA", json(response).getString("messageId"));
            assertEquals("Request Unauthorized", json(response).getString("response"));
        }
        verify(messageQueue, never()).getMessageStatus(any());
    }

    @Test
    public void testGetStatus_GivenTheEnqueuePath_StillExpect405() throws Exception {
        HttpResponse<Buffer> response = get("/messages/enqueue", credentials("service1", "replaceme"));

        assertEquals(405, response.statusCode());
    }

    private HttpResponse<Buffer> get(String path, MultiMap headers) throws Exception {
        return await(client.get(server.actualPort(), "localhost", path).putHeaders(headers).send());
    }

    private HttpResponse<Buffer> post(String body, MultiMap headers) throws Exception {
        return await(client.post(server.actualPort(), "localhost", "/messages/enqueue")
                .putHeaders(headers)
                .putHeader("Content-Type", Constants.APPLICATION_JSON)
                .sendBuffer(Buffer.buffer(body)));
    }

    private static MultiMap credentials(String service, String key) {
        return MultiMap.caseInsensitiveMultiMap()
                .add("vigilant-service", service)
                .add("vigilant-key", key);
    }

    private static JsonObject json(HttpResponse<Buffer> response) {
        return response.bodyAsJsonObject();
    }

    private static <T> T await(io.vertx.core.Future<T> future) throws Exception {
        return future.toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS);
    }
}

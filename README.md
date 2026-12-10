# vigorous-clockwork-service

The most vigilant of potatoes!

An HTTP service on [Vert.x](https://vertx.io/) that accepts messages, queues them by priority,
and passes each to the handler for its type. A consumer drains the queue every five seconds.

## The API

Both endpoints need the `vigilant-service` header naming an allowed service and the
`vigilant-key` header holding the API key; without them they answer 401.

- **`POST /vigilant/messages/enqueue`** with `{"type": "...", "content": "..."}` answers 202 with
  the new message's `messageId`. A missing or unknown `type`, or a missing `content`, gets 400
  (empty content is fine). When the queue is full it answers 503 with `Retry-After: 5`.
- **`GET /vigilant/messages/{messageId}`** answers 200 with the message's `status`: `QUEUED`
  until it is handled, then `PROCESSED`, or `FAILED` if its handler threw. A failed message is not
  retried. Statuses are kept for an hour after handling (see Configuration); after that, and for
  an id that was never issued, it answers 404.

Message types are `LOG`, which is logged, and `TEST_HP` and `TEST_LP`, which exist for testing:
a high and a low priority type whose handlers do nothing. `TEST_HP` messages are handled before
any other waiting message; within a priority, messages are handled in the order they arrived.

## Running it

Needs JDK 25. The app refuses to start without a real API key (see Configuration), so pass one:

```bash
VIGILANT_API_KEY=local-dev-key ./mvnw compile exec:java                     # from the build output
./mvnw package && VIGILANT_API_KEY=local-dev-key java -jar target/vigorous-clockwork-service-0.0.1-SNAPSHOT.jar
```

Or as a container, which needs only Docker:

```bash
docker build -t vigorous-clockwork-service .
docker run --rm -p 8080:8080 -e VIGILANT_API_KEY=local-dev-key vigorous-clockwork-service
```

`scripts/curls.txt` has an example request, using `local-dev-key`.

GitHub Actions builds and tests the image on every push and pull request (`.github/workflows/ci.yml`).
When that passes for a push to `master`, the same workflow pushes the image it tested to Docker Hub
as `ehage/vigorous-clockwork-service:latest` and `:sha-<commit>`, so a commit that fails its tests
is never published.

## Configuration

`src/main/resources/application.properties`. A `-D` system property of the same name overrides a
key, and so does an environment variable named in upper case with dots as underscores and dashes
removed:

| Key | Environment variable | Default |
| --- | --- | --- |
| `server.port` | `SERVER_PORT` | 8080 |
| `server.servlet.context-path` | `SERVER_SERVLET_CONTEXTPATH` | the root |
| `vigilant.api.key` | `VIGILANT_API_KEY` | none: the app refuses to start while the key is blank, `replaceme` or `localDefault` |
| `vigilant.api.allowedServices` | `VIGILANT_API_ALLOWEDSERVICES` | none; comma-separated |
| `vigilant.queue.capacity` | `VIGILANT_QUEUE_CAPACITY` | 10000 messages waiting, across both priorities |
| `vigilant.status.retention` | `VIGILANT_STATUS_RETENTION` | `PT1H`: how long a handled message's status is kept, as an ISO-8601 duration |

The app refuses to start, naming the setting, if the capacity is not a positive whole number or
the retention is not a duration longer than zero.

Log levels are in `src/main/resources/logback.xml`.

## Tests

From the project root, in bash (Git Bash on Windows):

```bash
./fr-clockwork test:unit          # the unit tests, with coverage in target/site/jacoco
./fr-clockwork test:acceptance    # packages the app, starts it, runs the acceptance suite, stops it
```

Both need JDK 25; the script finds it on the PATH, in `JAVA_HOME`, or in Temurin's Windows install
folder. `test:acceptance` starts its own copy of the app on port 18080 (`FR_CLOCKWORK_PORT` to
change it) with a random key, so an app you are running on 8080 is left alone. Its log goes to
`target/fr-clockwork-app.log`. Arguments after the command go to Maven, e.g.
`./fr-clockwork test:unit -Dtest=MessageQueueTest`.

To run the acceptance suite against an app you started yourself, see `acceptance-tests/README.md`.

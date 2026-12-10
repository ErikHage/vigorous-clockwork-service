# vigilant-potato

The most vigilant of potatoes!

An HTTP service on [Vert.x](https://vertx.io/) that accepts messages on
`POST /vigilant/messages/enqueue` and queues them by priority; a consumer drains the queue every
five seconds.

## Running it

Needs JDK 25. The app refuses to start without a real API key (see Configuration), so pass one:

```bash
VIGILANT_API_KEY=local-dev-key ./mvnw compile exec:java                     # from the build output
./mvnw package && VIGILANT_API_KEY=local-dev-key java -jar target/vigilant-potato-0.0.1-SNAPSHOT.jar
```

Or as a container, which needs only Docker:

```bash
docker build -t vigorous-clockwork .
docker run --rm -p 8080:8080 -e VIGILANT_API_KEY=local-dev-key vigorous-clockwork
```

`scripts/curls.txt` has an example request, using `local-dev-key`.

GitHub Actions builds the image on every push and pushes it from `master` to Docker Hub as
`ehage/vigorous-clockwork:latest` and `:sha-<commit>` (`.github/workflows/docker-image.yml`).

## Configuration

`src/main/resources/application.properties`. A `-D` system property of the same name overrides a
key, and so does an environment variable named in upper case with dots as underscores and dashes
removed:

| Key | Environment variable | Default |
| --- | --- | --- |
| `server.port` | `SERVER_PORT` | 8080 |
| `server.servlet.context-path` | `SERVER_SERVLET_CONTEXTPATH` | the root |
| `vigilant.api.key` | `VIGILANT_API_KEY` | none: the app refuses to start while the key is blank, `replaceme` or `localDefault` |
| `vigilant.api.allowedServices` | `VIGILANT_API_ALLOWEDSERVICES` | none |

Log levels are in `src/main/resources/logback.xml`.

## Tests

```bash
./mvnw verify                                     # unit tests
./mvnw -f acceptance-tests/pom.xml test           # acceptance tests, against the running app
```

See `acceptance-tests/README.md`.

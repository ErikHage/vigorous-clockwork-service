# vigilant-potato

The most vigilant of potatoes!

An HTTP service on [Vert.x](https://vertx.io/) that accepts messages on
`POST /vigilant/messages/enqueue` and queues them by priority; a consumer drains the queue every
five seconds.

## Running it

Needs JDK 21.

```bash
./mvnw compile exec:java                                   # from the build output
./mvnw package && java -jar target/vigilant-potato-0.0.1-SNAPSHOT.jar   # as a jar
```

`scripts/curls.txt` has an example request.

## Configuration

`src/main/resources/application.properties`. A `-D` system property of the same name overrides a
key, and so does an environment variable named in upper case with dots as underscores and dashes
removed:

| Key | Environment variable | Default |
| --- | --- | --- |
| `server.port` | `SERVER_PORT` | 8080 |
| `server.servlet.context-path` | `SERVER_SERVLET_CONTEXTPATH` | the root |
| `vigilant.api.key` | `VIGILANT_API_KEY` | `localDefault` |
| `vigilant.api.allowedServices` | `VIGILANT_API_ALLOWEDSERVICES` | none |

Log levels are in `src/main/resources/logback.xml`.

## Tests

```bash
./mvnw verify                                     # unit tests
./mvnw -f acceptance-tests/pom.xml test           # acceptance tests, against the running app
```

See `acceptance-tests/README.md`.

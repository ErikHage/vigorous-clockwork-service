# Acceptance tests

Black-box tests of the running app, over HTTP, written as prose over LMAX's
[simple-dsl](https://github.com/LMAX-Exchange/Simple-DSL). They exist so that changes to the app
(the move from Spring to Vert.x, Java upgrades, library upgrades) can be checked against what it
did before: this project does not depend on the app and pins its own dependencies, so changing
the app cannot change the tests.

```java
@Test
@DisplayName("rejects an allowed service sending the wrong key")
void rejectsWrongKey() {
    auth.checkEnqueueIsRejected("as: service", "forge: wrong key");
}
```

## Rules

1. **Specs are prose.** A spec passes `"name: value"` strings and nothing else, and imports only
   `AcceptanceSpec` and JUnit's annotations.
2. **Assertions live in the drivers.** No status code, header or JSON field outside `drivers/`.
3. **Each seam has one file.** Only `support/ApiClient` makes HTTP calls; only
   `drivers/Assertions` imports an assertion library (opentest4j).
4. **Nothing imports the app.** Status codes are copied into `support/StatusCodes`. The compiler
   enforces this: the app is not on this project's classpath.

## Running them

The simplest way, from the project root:

```bash
./fr-clockwork test:acceptance
```

It packages the app, starts it on port 18080 with a random key, runs the suite against it with
matching settings, and stops it.

The suite itself never starts the app. To run it against one you started yourself, from the
project root, in one terminal:

```bash
VIGILANT_API_KEY=local-dev-key ./mvnw compile exec:java
```

and in another:

```bash
./mvnw -f acceptance-tests/pom.xml test
```

Configuration comes from the environment, then `-D` system properties, then
`src/test/resources/acceptance.properties` (gitignored; copy `acceptance.properties.example`):

| Key | Meaning |
| --- | --- |
| `ACCEPTANCE_BASE_URL` | The app, with its context path: `http://localhost:8080/vigilant` |
| `ACCEPTANCE_SERVICE` | A service in the app's `vigilant.api.allowedServices` |
| `ACCEPTANCE_KEY` | The app's `vigilant.api.key` |
| `ACCEPTANCE_REQUEST_TIMEOUT_MS` | Optional, default 10000 |

A preflight probes the app once before any test. If the app is down, the URL lacks the context
path, the target is not this app, or the credentials are wrong, every test class reports the same
single message naming the fix, and no test runs.

CI (`.github/workflows/ci.yml`) builds the Docker image, starts the container with a random key,
waits for a 401 from the enqueue endpoint, runs the suite, stops the container and prints its log.

## How it hangs together

```
specs/*Test             what the app should do, in words
dsl/AcceptanceSpec      the entry: preflight, one World per test, the DSL modules, cleanup
dsl/*Dsl                parses the prose, resolves callers and names, calls a driver
drivers/*Driver         typed arguments in; every status, header and field, every assertion
drivers/Assertions      the expectation primitives
support/ApiClient       the only HTTP client; never throws on a status, never asserts
setup/                  config and the preflight
```

## Names and callers

The app authenticates by two headers, `vigilant-service` and `vigilant-key`, so a caller is that
pair. Every step that reaches the app takes `as:` first:

- `as: service`: the configured allowed service, sending the right key.
- `as: anonymous`: neither header.

Wrong credentials are derived from `service` with `forge: wrong key | unknown service | no key |
no service`, each wrong in exactly one way.

A message is named by an alias (`message: first`) so a later step can refer to it; generated
content carries the `acc-` prefix and a random suffix.

## Cleanup

Nothing to tear down: the app has no way to delete a message, and it consumes and drops every
message within about five seconds. The registry in `support/TestContext` is kept for the first
resource that can be deleted.

## Known-broken behaviour

Pinned as it behaves today, under a `// DocumentsCurrentBehavior:` comment naming the fix:

```bash
grep -rn "DocumentsCurrentBehavior" src
```

- A message with no `type` gets 500; it should get 400, like an unknown type. The driver method
  is named for today's status (`enqueueWithoutTypeFailsWithServerError`) and checks that the app
  still accepts a good message afterwards.

## The DSL dependency

`com.lmax:simple-dsl:3.0.0`. Its README shows class names from older versions (`RequiredParam`,
`new DslParams(...)`); the real ones are `RequiredArg`, `OptionalArg` and `DslParams.create`.
It reports one problem per call, binds unnamed arguments by position (so every argument here is
named), and matches names case-insensitively.

## Adding a test

1. Write the spec first, in the words you wish existed.
2. Add the step to the matching `dsl/*Dsl`: `DslParams.create`, resolve `as:` through the
   `World`, delegate. Document its parameters.
3. Add the driver method: caller first, then typed values. Statuses and fields live here.
4. A new kind of check goes into `drivers/Assertions` as a primitive.
5. Run the suite. Steps take `String...`, so only running proves a call is right.
6. Check the layering, from `src/test/java/com/tfr/vigilant/acceptance`:

```bash
grep -rlE "java\.net\.http|HttpURLConnection" .                         # support/ApiClient only
grep -rlE "org\.junit\.jupiter\.api\.Assertions|org\.assertj|org\.hamcrest|org\.opentest4j" .  # drivers/Assertions only
grep -rnE "\.(get|post|postRaw|put|delete)\(" dsl                       # Map.get/put only
grep -rn "^import" specs                                                # AcceptanceSpec + org.junit.jupiter.api
grep -rn "^import com\.tfr\." . | grep -v "import com\.tfr\.vigilant\.acceptance\."   # none
grep -rnoE '"[^"]*"' specs | grep -vE '"[^"]*[:=][^"]*"'                # titles, and the misuse spec
```

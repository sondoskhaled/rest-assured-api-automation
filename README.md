# rest-assured-api-automation

API test automation for the Books resource of FakeRESTApi, built with Java, REST Assured, TestNG, Maven and Allure.

## 1. Project Overview

**Purpose:** automated verification of the FakeRESTApi Books API, with repeatable local runs and readable reports.

**API under test**

| Item | Value |
|---|---|
| Base URL | `https://fakerestapi.azurewebsites.net` |
| Books resource | `/api/v1/Books` |
| API description | [OpenAPI document](https://fakerestapi.azurewebsites.net/swagger/v1/swagger.json) |

**Approach:** requests go through a service class, test data lives in JSON files, and each assertion is traceable to
either the OpenAPI document or behavior observed on the live API. The API is a public simulator that stores nothing, so
the tests verify requests and responses, not persistence.

## 2. Technologies

| Area | Tool | Version |
|---|---|---|
| Language | Java | 21 |
| Build | Maven | 3.9+ |
| HTTP client and assertions | REST Assured | 6.3.0 |
| Schema validation | REST Assured `json-schema-validator` | 6.3.0 |
| Test runner and data providers | TestNG | 7.12.0 |
| JSON (request/response bodies, test data) | Jackson `jackson-databind` | 2.23.0 |
| Reporting | Allure (`allure-testng`, `allure-rest-assured` / `allure-maven` / Allure Report) | 3.1.1 / 3.2.0 / 2.46.2 |
| Logging | SLF4J and Logback | 2.0.20 / 1.6.8 |
| Build rules | Maven Enforcer plugin | 3.6.3 |

## 3. Architecture and Design

The design is a Service Object Model: tests describe intent and assert; they do not build HTTP requests.

| Part | Responsibility |
|---|---|
| `services/BooksService` | One method per operation on the Books resource; returns the raw response |
| `specs/Specs` | Shared request specification (base URL, timeouts, report attachment, execution log) and response specifications (`okJson`, `okEmpty`, `notFound`) |
| `models/Book` | Request and response body |
| `config/Config` | Configuration lookup |
| `utils/TestDataReader` | Reads JSON test data into typed objects |
| `data/` (test) | Data records and TestNG data providers |
| `tests/` | Test intent, Allure steps and assertions |

## 4. Project Structure

```
rest-assured-api-automation/
├── pom.xml                      dependencies, plugins, JDK 21 enforcement
├── run-tests.sh                 local run: tests, Allure report, open it
├── .github/workflows/api-tests.yml   GitHub Actions workflow
└── src/
    ├── main/java/com/seniorqc/api/
    │   ├── config/Config
    │   ├── models/Book
    │   ├── services/BooksService
    │   ├── specs/Specs
    │   └── utils/TestDataReader
    └── test/
        ├── java/com/seniorqc/api/
        │   ├── data/            BookDataProviders, BookLifecycleData, ExistingBook
        │   └── tests/           BookLifecycleTest, BookContractTest, BookNotFoundTest
        └── resources/
            ├── config.properties
            ├── logback-test.xml         console and file logging
            ├── schemas/book.json        Book JSON schema
            ├── suites/regression.xml    default TestNG suite
            └── testdata/                book-lifecycle, existing-books, missing-book-ids (.json)
```

## 5. API Endpoints and Test Scenarios

| Method | Endpoint | Covered by |
|---|---|---|
| `GET` | `/api/v1/Books/{id}` | all three tests |
| `POST` | `/api/v1/Books` | lifecycle |
| `PUT` | `/api/v1/Books/{id}` | lifecycle |
| `DELETE` | `/api/v1/Books/{id}` | lifecycle |

`GET /api/v1/Books` (the list) is not covered.

Books are created with `POST /api/v1/Books`. `POST /api/v1/Books/{id}` is not part of the OpenAPI document, and the live
API answered it with `405 Method Not Allowed` (checked on 2026-11-30). No test covers that route.

**Sources of expectations**

- **Documented:** the OpenAPI document lists only status `200` for each operation, defines the `Book` schema, and gives a
  response body for `GET` only. It marks no property as required.
- **Observed:** everything else below, including all `404` responses and the echoed `POST` and `PUT` bodies.

### Book lifecycle characterization (`BookLifecycleTest`)

One data record and one ID (`1001`, outside the books the API serves) are used for every step.

| Step | Request | Expected |
|---|---|---|
| Baseline | `GET /api/v1/Books/1001` | `404` (observed) |
| 1 | `POST /api/v1/Books` | `200` (documented); body equals the submitted book (observed) |
| 2 | `GET` | `404`: the book was not stored (observed) |
| 3 | `PUT` | `200` (documented); body equals the submitted update (observed) |
| 4 | `GET` | `404`: the update was not stored (observed) |
| 5 | `DELETE` | `200` (documented); empty body (observed) |
| 6 | `GET` | `404`, the same as the baseline (observed) |

This is **not** a persistence test. The final `404` does not show that anything was deleted: the book never existed on
the server. If the API starts storing data, the test fails and its expectations must be reviewed.

The echoed bodies are also checked against the `Book` schema, although the OpenAPI document defines no response body for
`POST` or `PUT`.

### Existing book contract (`BookContractTest`)

`GET /api/v1/Books/1`: status `200`, JSON content type and schema (documented); `id` `1`, title `Book 1` and `pageCount`
`100` (observed). `publishDate` is generated per request and the text fields are filler, so their values are not compared.

### Missing book (`BookNotFoundTest`)

`GET /api/v1/Books/201`, one past the 200 books served: status `404`, content type `application/problem+json`, body
`status` `404` and `title` `Not Found` (all observed).

### Schema

[`schemas/book.json`](src/test/resources/schemas/book.json) follows the OpenAPI `Book` definition: property types,
`int32` ranges, the `date-time` format and no unknown properties. Because nothing is required, a body with missing
properties still passes; presence is checked only where a test compares values.

## 6. Prerequisites and Setup

- JDK 21. Other versions, including newer ones, are rejected by the build.
- Maven 3.9 or newer.
- Internet access (the API is public and needs no credentials).

The commands in this document have been run on macOS only.

### Quick Start

From the project root:

```bash
./run-tests.sh
```

The script selects JDK 21, runs the tests, builds the Allure report and opens it.

To run Maven directly, first point your shell to JDK 21:

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
```

```bash
mvn -version
```

The `Java version` line must start with `21`.

## 7. Configuration

Defaults are in [`src/test/resources/config.properties`](src/test/resources/config.properties).

| Property | Environment variable | Default |
|---|---|---|
| `baseUrl` | `BASE_URL` | `https://fakerestapi.azurewebsites.net` |
| `connectTimeoutMs` | `CONNECT_TIMEOUT_MS` | `10000` |
| `readTimeoutMs` | `READ_TIMEOUT_MS` | `30000` |

Precedence, highest first: system property (`-Dkey=value`), environment variable, `config.properties`.

The API needs no credentials. `baseUrl` must be an `http` or `https` URL without credentials, query string or fragment;
anything else is rejected, and the error does not repeat the value.

To target another environment without changing source code:

```bash
./run-tests.sh -DbaseUrl=https://fakerestapi.azurewebsites.net
```

```bash
BASE_URL=https://fakerestapi.azurewebsites.net ./run-tests.sh
```

## 8. Test Execution

The Maven commands below need `JAVA_HOME` set as shown in Quick Start.

Complete suite:

```bash
mvn clean test
```

A named suite from `src/test/resources/suites/` (`regression` is the default and the only one):

```bash
mvn clean test -Dsuite=regression
```

One test class:

```bash
mvn clean test -Dtest=BookLifecycleTest
```

Several test classes:

```bash
mvn clean test -Dtest='BookContractTest,BookNotFoundTest'
```

`run-tests.sh` passes extra arguments to Maven:

```bash
./run-tests.sh -Dtest=BookContractTest
```

It runs `mvn clean test`, then `mvn allure:report` (also when tests fail). It exits with Maven's test exit code, and does
not open a browser when `CI=true`.

## 9. Logging and Reporting

Build the report from the last test run (do not add `clean`):

```bash
mvn allure:report
```

```bash
open target/site/allure-maven-plugin/index.html
```

| Output | Location |
|---|---|
| Allure HTML report | `target/site/allure-maven-plugin/index.html` |
| Raw Allure results | `target/allure-results/` |
| Execution log | `target/logs/execution.log` |
| TestNG reports, including JUnit-style XML | `target/surefire-reports/` |

- Each test has a description; the lifecycle test shows one step per request.
- Every request and response is attached to the report.
- The execution log has one line per call: method, path, status and time. Headers and bodies are not logged.
- A failed run exits with a non-zero code. In Allure, a failed assertion is **Failed**; an unexpected error, such as an
  unreachable host, is **Broken**.

### Sensitive data

For requests sent through `Specs`, the values of these headers are masked: `Authorization`, `Proxy-Authorization`,
`Cookie`, `Set-Cookie`, `X-API-Key` and `X-Auth-Token`. Cookie values are masked too; cookie names and attributes stay
visible and can be asserted. Empty and whitespace-only response values are left as they are.

- In the Allure report, masked values appear as `*****` or `[REDACTED]`.
- Response values are masked before assertions run, so failure messages print `[REDACTED]`.
- A non-blank assertion on a masked header or response cookie verifies only that the original value was non-blank.
- An exact-value assertion cannot verify the original value of a masked field.
- A cookie sent as `name=""` counts as non-blank, because REST Assured reads the two quote characters as its value.
- Surefire's own XML report is disabled in `pom.xml`, because it records every system property, including `-D` values.

Masking works by name and does not cover everything:

- Add any new secret-bearing header to `SensitiveData.HEADERS`.
- Request and response bodies and query parameters are recorded as sent. Do not put secrets in them without extending
  the masking first.
- Do not use REST Assured's `log().all()`: it prints request cookie values to the console.
- Pass secrets as environment variables. A `-D` value is visible on the command line and in shell or CI history.

## 10. GitHub Actions

Workflow: [`.github/workflows/api-tests.yml`](.github/workflows/api-tests.yml).

**Status: not yet verified.** The workflow has not run on GitHub, and the project has not been run on Linux.

| Setting | Value |
|---|---|
| Trigger | Manual only (`workflow_dispatch`), no inputs |
| Runner | `ubuntu-26.04` |
| Java | Temurin 21, with Maven dependency caching |
| Permissions | `contents: read` |
| Secrets | None; the API needs no credentials |
| Time limits | 10 minutes for the test step, 15 for the job |
| Concurrency | One run per branch at a time; a newer run does not cancel a running one |
| Command | `./run-tests.sh` with `CI=true`; output is also written to `ci-console.log` |

To start a run: **Actions** → **API Tests** → **Run workflow**.

A failing test makes the run fail. Reports and logs are uploaded whether the run passes or fails.

### Artifact

Each run uploads `api-test-results-<run number>-<attempt>`, kept for 14 days.

| Path in the artifact | Content |
|---|---|
| `target/site/allure-maven-plugin/` | Allure report; open `index.html` |
| `target/allure-results/` | Raw Allure results, including requests and responses |
| `target/surefire-reports/` | TestNG HTML and XML reports (`testng-results.xml`, `junitreports/`) |
| `target/logs/execution.log` | One line per API call |
| `ci-console.log` | Full output of the run script |

Only files that exist are uploaded. If the build stops early, for example on a compile error, some of these are
missing. If checkout or Java setup fails, there is no artifact.

To view: download the artifact from the run page, extract it and open
`target/site/allure-maven-plugin/index.html`.

### Public visibility

In a public repository, treat run logs and artifacts as public: other GitHub users can read and download them. They
contain full request and response bodies, and runner details such as host name and file paths. The masking limits in
[Sensitive data](#sensitive-data) apply. Review what is published before adding authentication or any secret.

## 11. Adding Tests and Test Data

**More data for an existing test:** add a record to the matching file in `src/test/resources/testdata/`. Each record
runs as a separate test.

| File | Record | Rule |
|---|---|---|
| `book-lifecycle.json` | `id`, `create`, `update` | `id` must not exist on the server; give `publishDate` a time zone, for example `2026-01-15T10:00:00Z` |
| `existing-books.json` | `id`, `title`, `pageCount` | `id` from 1 to 200, with the values the API returns |
| `missing-book-ids.json` | an integer | an ID the API does not serve |

**A new test:**

1. Add a method to `BooksService` if the operation is not there yet.
2. Add a class under `src/test/java/com/seniorqc/api/tests/`, or a method to an existing one. Reuse `Specs` for common
   response checks.
3. For new data, add a JSON file and a `@DataProvider` in `BookDataProviders`.
4. Register a new class in `src/test/resources/suites/regression.xml`.

## 12. Known Limitations

- **Nothing is stored.** `POST`, `PUT` and `DELETE` answer successfully but change nothing.
- **Write responses prove little.** In observed behavior, `PUT` succeeds for IDs that do not exist and `DELETE` for books
  that were never there.
- **Dates without a time zone.** The API echoes a `publishDate` sent without a time zone unchanged, and returns
  `0001-01-01T00:00:00` when none is sent. Neither is a valid `date-time`, so the schema rejects both. The test data
  always includes a time zone.
- **Time zone conversion.** A `publishDate` sent with another offset is echoed converted to `+00:00`, so an exact
  comparison with the submitted value fails.
- **Public service.** Tests need network access and depend on the availability of a service outside this project.

# rest-assured-api-automation

API test automation for the Books resource of FakeRESTApi, built with Java, REST Assured, TestNG, Maven and Allure.

## 1. Project Overview

| Item | Value |
|---|---|
| Base URL | `https://fakerestapi.azurewebsites.net` |
| Books resource | `/api/v1/Books` |
| API description | [OpenAPI document](https://fakerestapi.azurewebsites.net/swagger/v1/swagger.json) |

## 2. Technologies

| Area | Tool | Version |
|---|---|---|
| Language and build | Java, Maven | 21, 3.9+ |
| HTTP, assertions, schema validation | REST Assured, `json-schema-validator` | 6.3.0 |
| Test runner and data providers | TestNG | 7.12.0 |
| JSON | Jackson `jackson-databind` | 2.23.0 |
| Reporting | `allure-testng`, `allure-rest-assured` / `allure-maven` / Allure Report | 3.1.1 / 3.2.0 / 2.46.2 |
| Logging | SLF4J, Logback | 2.0.20, 1.6.8 |

## 3. Architecture and Design

A Service Object Model: tests describe intent and assert, and do not build HTTP requests.

| Part | Responsibility |
|---|---|
| `services/BooksService` | One method per Books operation; returns the raw response |
| `specs/Specs` | Shared request and response specifications |
| `models/Book` | Request and response body |
| `config/Config` | Configuration lookup |
| `utils/TestDataReader` | Reads JSON test data |
| `data/` (test) | Data records and TestNG data providers |
| `tests/` | Test intent, Allure steps and assertions |

## 4. Project Structure

```
├── pom.xml
├── run-tests.sh                      tests, Allure report, open it
├── run-tests.bat                     the same for Windows
├── .github/workflows/api-tests.yml   GitHub Actions workflow
└── src/
    ├── main/java/com/seniorqc/api/   config, models, services, specs, utils
    └── test/
        ├── java/com/seniorqc/api/    data, tests
        └── resources/
            ├── config.properties, logback-test.xml
            ├── schemas/              book.json, books.json
            ├── suites/               regression.xml (default suite)
            └── testdata/             JSON test data
```

## 5. API Endpoints and Test Scenarios

| Method | Endpoint | Tested by |
|---|---|---|
| `GET` | `/api/v1/Books` | list |
| `GET` | `/api/v1/Books/{id}` | lifecycle, existing book, missing book |
| `POST` | `/api/v1/Books` | lifecycle |
| `PUT`, `DELETE` | `/api/v1/Books/{id}` | lifecycle |


### Book lifecycle (`BookLifecycleTest`)

All requests use one ID, `1001`, which the API does not serve.

| Step | Request | Expected |
|---|---|---|
| Baseline | `GET` | `404` |
| 1 | `POST` | `200`, body equals the submitted book |
| 2 | `GET` | `404`, the book was not stored |
| 3 | `PUT` | `200`, body equals the submitted update |
| 4 | `GET` | `404`, the update was not stored |
| 5 | `DELETE` | `200`, empty body |
| 6 | `GET` | `404`, the same as the baseline |

This is not a persistence test. The final `404` does not show that anything was deleted, because the book never existed.
The echoed bodies are also checked against the `Book` schema.

### Book list (`BookListTest`)

`GET /api/v1/Books`: `200`, JSON, a non-empty array in which every item matches the `Book` schema. The number of books is
not checked.

### Existing book (`BookContractTest`)

`GET /api/v1/Books/1`: `200`, JSON, matches the schema, `id` `1`, title `Book 1`, `pageCount` `100`.

### Missing book (`BookNotFoundTest`)

`GET /api/v1/Books/201`: `404`, `application/problem+json`, `status` `404`, `title` `Not Found`.

[`schemas/book.json`](src/test/resources/schemas/book.json) checks types, `int32` ranges, the `date-time` format and
unknown properties. Missing properties pass, because none is required.

## 6. Prerequisites and Setup

- JDK 21 and Maven 3.9 or newer.
- Internet access. The API needs no credentials.

Check both:

```bash
java -version
```

```bash
mvn -version
```

`mvn -version` must report Java 21, because the build rejects other versions. If it reports another version, set
`JAVA_HOME` to your JDK 21. Windows has not been verified.

### Quick Start

From the project root:

```bash
mvn clean test
```

In Bash, you can use the script instead. It runs the tests and builds the Allure report, and opens it on macOS:

```bash
./run-tests.sh
```

On Windows, use `run-tests.bat` in Command Prompt, or this in PowerShell (not yet verified on Windows):

```powershell
.\run-tests.bat
```

## 7. Configuration

Defaults are in [`config.properties`](src/test/resources/config.properties).

| Property | Environment variable | Default |
|---|---|---|
| `baseUrl` | `BASE_URL` | `https://fakerestapi.azurewebsites.net` |
| `connectTimeoutMs` | `CONNECT_TIMEOUT_MS` | `10000` |
| `readTimeoutMs` | `READ_TIMEOUT_MS` | `30000` |

Precedence, highest first: `-Dkey=value`, environment variable, `config.properties`.

`baseUrl` must be an `http` or `https` URL without credentials, query string or fragment. To target another environment:

```bash
mvn clean test -DbaseUrl=https://fakerestapi.azurewebsites.net
```

Or, in Bash, with an environment variable:

```bash
BASE_URL=https://fakerestapi.azurewebsites.net ./run-tests.sh
```

## 8. Test Execution

Complete suite:

```bash
mvn clean test
```

A suite file from `src/test/resources/suites/`:

```bash
mvn clean test -Dsuite=regression
```

One or several test classes:

```bash
mvn clean test -Dtest=BookLifecycleTest
```

```bash
mvn clean test -Dtest='BookContractTest,BookNotFoundTest'
```

Bash option: `run-tests.sh` passes extra arguments to Maven, builds the report even when tests fail, and exits with a
non-zero code on failure. It does not open a browser when `CI=true`.

```bash
./run-tests.sh -Dtest=BookContractTest
```

## 9. Logging and Reporting

Build the report from the last test run (do not add `clean`), then open it:

```bash
mvn allure:report
```

```bash
open target/site/allure-maven-plugin/index.html
```

| Output | Location |
|---|---|
| Allure HTML report, with every request and response | `target/site/allure-maven-plugin/index.html` |
| Raw Allure results | `target/allure-results/` |
| Execution log: method, path, status and time | `target/logs/execution.log` |
| TestNG reports, including JUnit-style XML | `target/surefire-reports/` |

In Allure, a failed assertion is **Failed** and an unexpected error, such as an unreachable host, is **Broken**.

### Sensitive data

For requests sent through `Specs`, the values of `Authorization`, `Proxy-Authorization`, `Cookie`, `Set-Cookie`,
`X-API-Key`, `X-Auth-Token` and all cookies are masked in reports and failure messages.

- Tests see masked response values too. A non-blank assertion proves only that the original was non-blank (`name=""`
  counts as non-blank); an exact-value assertion cannot check the original.
- Masking works by name. Add new secret headers to `SensitiveData.HEADERS`.
- Request and response bodies and query parameters are **not** masked.
- Do not use `log().all()`: it prints request cookie values.
- Pass secrets as environment variables, never with `-D`.
- Surefire's XML report stays disabled, because it records system properties.

## 10. GitHub Actions

The [API Tests workflow](.github/workflows/api-tests.yml) runs the regression suite on Ubuntu. It supports manual runs and is scheduled daily at
09:37 Cairo time.

**Run it manually:** open **Actions** → **API Tests** → **Run workflow**.

**Get the results:** open the finished run and, under **Artifacts**, download
`api-test-results-<run number>-<attempt>`. It is kept for **14 days** and holds the reports and logs. Extract it and
open `target/site/allure-maven-plugin/index.html`. The full script output is in `ci-console.log`.

**Verification:** The first manual GitHub run passed all three tests on Ubuntu. The current four-test suite passed locally. Scheduled runs and artifact upload after a failure still need verification on GitHub.

In a public repository, treat logs and artifacts as public. The masking limits in [Sensitive data](#sensitive-data)
apply.

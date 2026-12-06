---
name: best-practices
description: Java + REST Assured + Cucumber API test automation standards for this project — project layout, naming, POJOs, configuration, endpoints, request and response specifications, response reading, assertions, logging, feature files, step definitions, hooks, scenario state (TestContext), API classes, reporting (Reporting Labs), Javadoc, formatting, dependencies and Git workflow. Use this skill whenever writing, generating, reviewing, refactoring, or debugging any POJO, utility, assertion, logger call, config value, endpoint, feature file, step definition, hook, TestContext, API class, TestRunner or report setup in this project, even if the request doesn't mention "best practices".
user-invocable: false
---

# REST API Test Automation Best Practices

These rules describe how this framework is built today. Follow them for every change, and update
this file in the same pull request when a rule changes.

## 1. Project layout

```
src/
├── main/java/                                  # THE FRAMEWORK
│   ├── Api/                                    # One class per API (<Name>Api), plus ApiClient and LoginApi
│   ├── ApiDataBuilder/                         # One Test Data Builder per API (<Name>ApiDataBuilder)
│   ├── Assertion/Assertions                    # Logging assertions (PASS/FAIL lines), no test library
│   ├── Cleanup/OrphanSweep                     # Deletes test data that earlier runs left behind
│   ├── Context/                                # TestContext (per-scenario state), AuthSession (run's session)
│   ├── Logger/Log                              # The single shared logger
│   ├── Pojo/                                   # Request models (JSON via Jackson; Product is multipart)
│   ├── Resources/GlobalEnum                    # API endpoint paths
│   ├── Setup/                                  # Setup data shared by hooks and steps (<Name>Setup)
│   ├── Specification/Specifications            # Request/response specs: Place, login, e-commerce
│   └── Utilities/                              # ConfigReader, ResponseUtils, Retry, ApiCall
├── test/java/                                  # THE TESTS
│   ├── cucumber/Options/
│   │   └── TestRunner                          # JUnit runner: classpath:features, glue, report plugins
│   ├── StepDefinition/                         # One step class per API (<Name>ApiStepDefinition), plus Common and Login
│   │   └── Hooks/                              # One hook class per API (<Name>Hooks): setup and cleanup;
│   │                                           # CommonHooks: hooks for the whole run (@BeforeAll orphan sweep)
│   ├── Cleanup/OrphanSweepTest                 # Unit tests, in the package of the class they test
│   ├── Conventions/                            # Convention tests: feature files, architecture (ArchUnit), code style
│   └── Utilities/RetryTest
└── test/resources/                             # Non-Java files the tests read, from the classpath
    ├── features/                               # One feature file per API (<Name>Api.feature)
    ├── Global.properties                       # Settings: base URI, API key, cleanup retry, sweep age
    ├── secrets.properties.example              # Template for the git-ignored secrets.properties
    ├── files/                                  # Test files (placeholder image for Create Product)
    ├── logback-test.xml                        # Log format and outputs
    └── reporting-labs.properties               # Reporting Labs: title, BDD steps, maskKeys
```

- Framework code (everything tests use: API classes, builders, assertions, setup, specs, utilities, POJOs) goes in
  `src/main/java`. It never uses a test library (Cucumber, JUnit), so it works under any test runner.
- Tests go in `src/test/java`: the runner, step definitions, hooks, and unit tests of framework code. A unit test keeps
  the package of the class it tests (`src/test/java/Utilities/RetryTest` for `Utilities.Retry`).
- Non-Java files the tests read go in `src/test/resources` and are loaded from the classpath: feature files
  (`features/`, `classpath:features`), config, test files and `logback-test.xml`. Never build a path from `user.dir`.
- Helpers (`Specifications`, `ConfigReader`, `ResponseUtils`) are final classes with a private constructor and only static methods.
  Use them through static imports; never extend them or create instances. One class per responsibility.

## 2. Naming

| Item                      | Convention                                                           | Example                                                                   |
|---------------------------|----------------------------------------------------------------------|---------------------------------------------------------------------------|
| Class, enum               | PascalCase                                                           | `Assertions`, `GlobalEnum`                                                |
| Method                    | camelCase                                                            | `getPropertiesValue`, `defaultRequestSpecification`, `logInformation`     |
| Step definition method    | camelCase, from the step text                                        | `addPlacePayloadWith`, `userCallsWithHttpRequest`                         |
| Variable, parameter       | camelCase                                                            | `baseUri`, `globalKey`                                                    |
| Constant (`static final`) | UPPER_SNAKE_CASE                                                     | `PROPERTIES_FILE`, `REQUEST_LOG_FILE`                                     |
| Enum constant             | UPPER_SNAKE_CASE, no `API` suffix                                    | `ADD_PLACE`, `GET_PLACE`, `DELETE_PLACE`                                  |
| Properties key            | lowercase, dot-separated                                             | `api.base.uri`, `api.key`                                                 |
| Package                   | PascalCase (existing project style)                                  | `Pojo`, `Resources`, `Assertion`, `Logger`, `Api`, `Context`              |
| POJO field                | camelCase; map a different JSON key with `@JsonProperty`             | `phoneNumber` → `"phone_number"`                                          |
| Feature file              | PascalCase, one per API area                                         | `PlaceApi.feature`                                                        |
| Cucumber tag              | PascalCase with `@`; Reporting Labs metadata uses the library shapes | `@PlaceApi`, `@AddPlace`, `@Smoke`; `@P1`, `@critical`, `@owner:Shantanu` |
| Branch                    | `<type>/<short-name>`; type `feature`, `refactor`, `fix` or `chore`  | `feature/add-place-scenario`, `refactor/single-responsibility`            |

- Never name a method the same as a library method it calls unqualified (a custom `assertEquals` that called
  `assertEquals(...)` without its class name would call itself).
- Avoid naming a package after a class it uses (`Logger` vs SLF4J's `Logger`); prefer names that don't clash.

## 3. POJOs

- Private fields, a getter for each, and a **fluent setter** that returns `this` (enforced by
  `ArchitectureConventionsTest`):

  ```java
  public AddPlace setName(String name) {
      this.name = name;
      return this;
  }
  ```

- Fields, getters and setters are camelCase. When the API's JSON key differs, map it on the field:

  ```java
  @JsonProperty("phone_number")
  private String phoneNumber;
  ```
- POJOs hold data only: no API calls, assertions or logging.

## 4. Configuration

- Settings live in `src/test/resources/Global.properties` as `key = value`, without quotes. `ConfigReader` loads it
  from the classpath, so an edit takes effect on the next build and run.
- Read them only through `ConfigReader.getPropertiesValue("key")`. Never hard-code a base URI, API key or
  other setting in Java code.
- A missing key returns `null` and logs a warning, so check spelling and case first when a value is `null`.
- Real secrets (passwords, tokens, private keys) are never committed. The current `api.key` is the
  practice API's public demo key.
- Credentials live in the git-ignored `src/test/resources/secrets.properties` (template: the committed
  `secrets.properties.example`). Read them only through `ConfigReader.getSecretValue("key")`, which fails fast with a
  clear message if the file or key is missing. Never log a secret's value.

## 5. Endpoints

- Every endpoint path is a constant in `GlobalEnum`, read with `getResource()`.
- Paths start with `/` and are relative to `api.base.uri`.
- Add a new endpoint as a new constant; never hard-code a path elsewhere.
- An endpoint that creates something declares the JSON path of the new id as its second value (`ADD_PLACE("/…", "place_id")`).
  `ApiClient` uses it to register created ids for cleanup; an endpoint without it is never cleaned up.
- Feature files name endpoints by constant (`"ADD_PLACE"`); steps resolve them with `GlobalEnum.valueOf(...)`.
  Renaming a constant means updating those strings in the feature files too.

## 6. Requests and responses

- Every request starts from one of the shared specs (`defaultRequestSpecification()` for Place,
  `ecomRequestSpecification()` for Product, `ecomStatusOnlyRequestSpecification()` for Order,
  `loginRequestSpecification()` for login), never a new one.
- Each spec is built once per run and reused. `defaultRequestSpecification()` (Place: API key, JSON, logging),
  `ecomRequestSpecification()` (e-commerce: logging, no content type for multipart),
  `ecomStatusOnlyRequestSpecification()` (e-commerce, for responses that carry personal data: request logged, response
  status only) and `loginRequestSpecification()` (JSON only, no logging, because it carries credentials). Logged specs share one stream
  to requestLogs.txt.
- The e-commerce specs mask the `Authorization` header with a `RequestLoggingFilter` blacklist for requestLogs.txt, plus
  a `LogConfig` blacklist for REST Assured's own `log()` (a safeguard when debugging). Send the header with `Specifications.AUTHORIZATION_HEADER`,
  so the name you send is the name that gets masked.
- Every response is checked against the shared response spec with
  `.then().spec(defaultResponseSpecification()).extract().response()`. It only expects JSON content;
  status codes are verified in the steps, so each scenario can expect its own code and the check is logged.
- Request bodies are built in the API's data builder (`PlaceApiDataBuilder` for Place), one per API: POJOs for anything beyond a single field.
  Fixed test values (location, accuracy) are named constants there, never inline numbers.
- Setup that only needs a valid entity uses a default builder method (`defaultAddPlacePayload()`) with named
  fake constants: the Test Data Builder pattern.

## 7. Reading responses

- Read values with `getJsonPath(response, "path")`, which supports nested paths like `location.lat`.
- It returns `null` (and logs a warning) for a missing path, so a wrong path fails as a clear
  assertion instead of a `NullPointerException`.

## 8. Assertions

- Verify only through `Assertions`:
  - `assertEquals(description, expected, actual)` for any value.
  - `assertHttpStatus(response, code)` for an exact HTTP status; on a wrong status it logs both codes and points to
    requestLogs.txt; it never logs the body. Assert the exact code from the API contract, not just "any 2xx".
  - `assertHttpOk(response)` (200) and `assertHttpNotFound(response)` (404) are named shortcuts for it. Add a new
    shortcut only for a status that several steps check.
  - `assertNoViolations(description, violations)` for checks that collect problems (convention tests): every
    violation is reported in one run, one per line.
- All of them log `PASS | ...` or `FAIL | ...` with expected and actual values, then throw an `AssertionError` on failure.
- Don't call JUnit's `assertEquals` directly in tests; the result would not be logged.
- **Expected before actual**, always. Reversed, failures read the wrong way round.
- The description starts with `Verify` and names what is being checked:
  `"Verify status in response body"`, not just `"Verify"`.

## 9. Logging

- Use only `Logger.Log`: `logInformation`, `logWarning`, `logError`, via static import.
  Never use `System.out.println` (enforced by `ArchitectureConventionsTest`).
- Log actions at INFO in plain language, including the values involved.
- Log a warning for something unexpected that doesn't fail the test (missing key, missing JSON path),
  and an error before re-throwing an exception.
- Don't log every successful read; the PASS lines already show the values that matter.
- Never log secrets (API keys, passwords, tokens).
- Output format: `HH:mm:ss | LEVEL | message` on the console, and one file per run in `target/logs/`.

## 10. Javadoc and comments

- Every class and every public method has Javadoc (`/** ... */`, generated with `/**` + Enter in IntelliJ).
- Exception: step definitions, whose annotation text already documents them. Give a step a short Javadoc
  only when its behaviour isn't obvious from the text: it reuses or is reused by another step, reads state
  from an earlier step, or makes extra API calls.
- The first sentence says what it does; add a second line only for non-obvious behaviour
  (caching, fixed values, what `null` means).
- `@param`, `@return` and `@throws` each have a description, not just the name.
- Inline `//` comments explain *why*, not *what*. Delete comments that only repeat the code
  (`// Variables`, `// Enums`) and Cucumber's generated `// Write code here...` comments.

## 11. Formatting

- Single-class imports (`import java.io.IOException;`), no wildcards, static imports included
  (`import static Logger.Log.logInformation;`). Checkstyle's `AvoidStarImport` enforces it.
- Reformat Java files before committing: **Ctrl+Alt+L** (format) and **Ctrl+Alt+O** (optimize imports) in
  IntelliJ. Don't reformat Markdown files; it breaks code samples.
- One builder call per line for long chains (`RequestSpecBuilder`, fluent setters).
- No blank line directly after an opening `{`.
- Braces on every `if` / `else`, even for a single line.
- Checkstyle (`checkstyle.xml` in the project root) enforces these rules through `Conventions/CodeStyleConventionsTest`,
  reported with the other convention tests: 120-character lines, single-class and no unused or redundant imports, Javadoc on every class
  (package-private included) and public method (`@Test` and step methods exempt, hooks not), braces, and no empty
  block or `catch` without a comment explaining why. `PackageName` is left out: packages are PascalCase.
- Checkstyle checks `.java` files only, so no tool reads `secrets.properties`. A new rule is added
  to `checkstyle.xml` and proven to fail with a throwaway class before it is committed.

## 12. Dependencies

- Declared in `pom.xml`. Libraries the framework code in `src/main/java` uses (REST Assured, Jackson, Logback) have the
  default scope; libraries only tests use (Cucumber, Reporting Labs) use `<scope>test</scope>`.
- Add or upgrade a dependency only in its own pull request, or as part of the feature that needs it,
  and say why in the description.
- Prefer a current version when adding a dependency; check mvnrepository first.
- Every build plugin in `pom.xml` has a pinned `<version>`, so Maven never picks a default that differs between
  machines. To change one, pin the new version in its own commit.
- Code checks run as convention tests (test-scope libraries, reported through `assertNoViolations`), not as build
  plugins, so one run reports every problem. The Checkstyle engine stays on 10.x: 11.x and later need Java 17 to run.

## 13. Test data

- The repository is public: never use real personal data (names, phone numbers, emails, addresses)
  anywhere in the code or feature files. Use clearly fake values such as `"Test Place 1"`, `9999999999`
  and `https://example.com`.
- Every product a test creates is named with `ProductApiDataBuilder.TEST_PRODUCT_PREFIX` ("Test Product …");
  `createProductPayload` rejects any other name. The prefix is how the orphan sweep recognises test data, so never
  bypass it, and never give a product you create by hand a "Test Product…" name unless the sweep may delete it.

## 14. Generated files

Never commit build output, IDE files or local secrets. `.gitignore` covers:
`target/`, `.idea/`, `*.iml`, `requestLogs.txt`, `reporting-labs.history.json` and `src/test/resources/secrets.properties`
(local credentials).

## 15. Git workflow

- `main` is protected: every change goes through a `<type>/<name>` branch and a pull request reviewed by
  the code owner (`.github/CODEOWNERS`).
- One topic per branch and pull request; keep them small. Within a branch, commit in small working steps.
- Stage files explicitly (`git add <files>`); check `git status` before committing.
- Commit messages: imperative, describe the result — `Add API config, endpoint enum and request utilities`.
  Use a second `-m` for a bullet list of details when helpful.
- Pull request description sections: **Summary**, **Why**, **Changes**, **How to verify** (only what was actually
  run) and **Notes**. GitHub pre-fills them from `.github/pull_request_template.md`.
- Every pull request gets an automatic AI review (`.github/workflows/ai-review.yml`); fix or answer each comment. It
  is advisory: the convention tests are the gate.
- Pull requests are squash-merged (the only merge option on GitHub): one commit on `main` per pull request, with the
  PR title and description as its message. GitHub deletes the remote branch. Then locally `git switch main`,
  `git pull`, `git branch -D <type>/<name>`: `-D`, because the squash commit is new, so Git can't see the branch as
  merged. Before `-D`, `git diff main <type>/<name>` prints nothing when nothing would be lost.

## 16. Feature files and step definitions

### Feature files

```gherkin
@PlaceApi @owner:Shantanu @feature:Place
Feature: Place API
  Add, get and delete places through the Place API.

  @AddPlace @Smoke @P1 @critical
  Scenario Outline: Add a place and verify it can be fetched
    Given Add Place payload with "<Name>" "<Address>" "<Phone Number>" "<Language>" "<Website>" "<Types>"
    When User calls "ADD_PLACE" with "POST" http request
    Then the API call succeeds with status code 200
    And the place created maps to "<Name>" using "GET_PLACE"

    Examples:
      | Name         | Address         | Phone Number | Language | Website                    | Types    |
      | Test Place 1 | 123 Main Street | 9876543210   | English  | https://example.com/place1 | Engineer |
```

- One feature file per API area, with a feature-level tag (`@PlaceApi`) and a one-line description.
- Scenario names say what is verified, as a short sentence that matches the steps actually in it.
- A scenario that changes data verifies the change with a follow-up read, not just the call's own response:
  after Add, GET finds the place; after Delete, GET no longer finds it.
- Tags are enforced by `FeatureFileConventionsTest`: every Feature has `@owner:<Name>`, `@feature:<Name>` and the
  matching API tag (`@feature:Place` → `@PlaceApi`); every scenario has exactly one action tag
  (`@<Add|Create|Delete><Feature>`), at least one run tag (`@Smoke`), exactly one priority (`@P0`–`@P4`), exactly one severity (`@blocker`, `@critical`, `@major`,
  `@minor`, `@trivial`) and at least one `Then` step. Any other tag fails the build; a new verb or run tag is added to
  `ACTION_VERBS` / `RUN_TAGS` in `FeatureFileReader` on purpose. `@owner:`/`@feature:` go on the Feature only; tags
  never go on an `Examples:` block; `Rule:` blocks are not supported (the tests stop with an error).
- Steps are written in plain language. Values are passed as quoted strings or numbers, never as code
  (`"Engineer"`, not `"['Engineer']"`).

### Step definitions

- Step text in the annotation must match the feature text exactly; Cucumber links them by text, so change
  both together.
- New steps start as stubs that `throw new io.cucumber.java.PendingException();`, fully qualified so no import
  is added and removed again. Never leave a step body empty: an empty step passes and hides that nothing was tested.
- Use every step parameter. A parameter that the body ignores (or a value hard-coded instead of it)
  makes the feature lie about what is tested.
- Keep state between steps in `TestContext` (§17), never in fields of the step class.
- Every `@Then` verifies its outcome through `Assertions`, in the step or in a method of its own class; a Then step
  that only logs fails `ArchitectureConventionsTest`. Steps and hooks never call `given()`; Api classes never assert.
- The HTTP-call step (in `CommonStepDefinition`) accepts any REST Assured `Method` (case-insensitive) and sends through `ApiClient`,
  which uses `request(Method, path)`. An unknown method logs an error and throws `IllegalArgumentException`, so a typo fails clearly.
- Steps that send a request call `ApiClient.send(...)`; a step class never calls another step class's step methods.
- Each step logs its action with `logInformation`, and verification steps log before they check.

## 17. Scenario state, hooks and the API layer

- Scenario state (request, response, ids) lives in `Context.TestContext`. cucumber-picocontainer creates one
  instance per scenario and injects it into every step and hook class that takes it in its constructor.
- Never share state through `static` fields, and never create glue classes with `new`: `new PlaceApiStepDefinition()`
  gets its own empty state, not the scenario's.
- Hooks live in `StepDefinition/Hooks/`, one class per API (`PlaceHooks`, `ProductHooks`). Setup hooks are scoped by tag (`@Before("@DeletePlace")`), because
  different scenarios need different data. Use them for setup the reader doesn't need to see; business setup the
  scenario is about stays a visible step.
- Teardown is driven by resource tracking, not by tags: whoever creates a resource registers it at once (before any check that could fail):
  `ApiClient` for calls from steps, via the endpoint's id path, and setup hooks with `testContext.addCreatedId(endpoint, id)`.
  The untagged `@After` cleanup hook deletes every tracked resource after every scenario, passed or failed.
- Cleanup never fails a scenario. "Deleted" and "already gone" are logged as info (Place: 200 and 404; products: 200,
  and 400 with "Product not found…"; orders: 200, and 400 with "Order not found"); any other status or exception is logged as a
  warning with the status, plus the body only for APIs without personal data (Place, Product).
- Hooks depend on `TestContext`, Api classes, data builders and Setup classes, never on step classes. When a hook creates
  data a step uses, add a `#` comment in the scenario that names the hook.
- A setup hook verifies its own call (`assertHttpOk`), so a failed setup fails in the hook and skips the steps.
- `Api` classes build the unsent requests their steps use (`getPlaceRequest`, `getOrderRequest`) and send requests for
  hooks (`addPlace`, `deletePlace`), reusing those builders and returning the `Response`: no state, no assertions.
  Steps never call `given()` themselves. Endpoints come from `GlobalEnum` constants (`GlobalEnum.ADD_PLACE`),
  not strings.
- `ApiClient` is injected (PicoContainer), not static, because it uses the scenario's `TestContext`.
  Shared classes (`ApiClient`, `CommonStepDefinition`) contain no resource-specific conditions.
- `@Before` hooks run before the `Background`, so a setup hook that needs the e-commerce session gets it from
  `LoginApi.session()` itself.
- `LoginApi` logs in once per run and keeps the immutable `AuthSession` in a static field: a deliberate exception to
  "no static state", because the session is run-scoped and never changes. Scenario state stays in `TestContext`.
- Facts about an API's contract that steps and hooks both need (e.g. `ProductApi.PRODUCT_NOT_FOUND_MESSAGE`) live in that
  API's class, once. Status codes use the JDK's `java.net.HttpURLConnection` constants (`HTTP_OK`, `HTTP_CREATED`,
  `HTTP_BAD_REQUEST`), never bare numbers.
- `Api` classes may also return unsent requests (`createProductRequest`, `getProductRequest`, `deleteProductRequest`).
  Steps store them, and the generic http step sends them through `ApiClient`, so created ids are registered for cleanup.
  Methods that send for hooks reuse those builders instead of repeating them.
- Setup data that more than one hook or step needs is created by a `Setup/` class (`ProductSetup`, `OrderSetup`),
  injected like `TestContext`. It builds, sends, registers the id for cleanup before asserting, and stores the id
  in `TestContext`; callers pass the session and keep their own "why" log line.
- When one resource references another (an order references a product), its cleanup hook runs first:
  `@After(order = 20000)`. For `@After`, a higher order runs first.
- Cleanup deletes go through `Retry.sendWithRetry(() -> api.deleteX(id, session), "delete x " + id)`. Only 5xx and
  network errors are retried (settings `cleanup.retry.*` in `Global.properties`); 4xx never is. The pause between
  tries is the only allowed `Thread.sleep`.
- Never delete a parent while its child still exists: a cleanup hook that couldn't delete a child calls
  `testContext.markCleanupFailed(endpoint)`, and the parent's cleanup checks `hasCleanupFailed` and keeps (and logs)
  its data instead.
- Framework logic the live API can't trigger (retries, failure paths) gets JUnit unit tests with fake responses
  (`ResponseBuilder`), in the same package as the class under test (`Utilities/RetryTest`). Each test checks the
  result and how many calls were made, so it fails if the behaviour is wrong. Rules that depend on time take the
  clock as a parameter (`Instant now`), so a test can fix it (`Cleanup/OrphanSweepTest`).
- A test class contains only its `@Test` methods. Reading, parsing, importing, shared conditions and other helper
  logic go into a separate package-private `final` class in the same package, named after what it does
  (`FeatureFileReader`, `ArchitectureCheck`), never `…Helper`. Framework logic lives in `src/main`, and its unit test
  only tests it (`Retry` / `RetryTest`).
- Hooks for the whole run go in `CommonHooks` (`@BeforeAll`, `public static void`, no `TestContext`). They must never
  throw: an exception there aborts the whole run, including scenarios that don't need that API. Wrap only the call that
  can fail in `try`, so the `catch` message is always true, then log a warning and return. Catch
  `Exception | AssertionError`: the shared response spec throws `AssertionError`, which `catch (Exception e)` misses.
- The orphan sweep deletes only what is certainly ours and old enough (owner + `TEST_PRODUCT_PREFIX`, age from the
  MongoDB id at least `sweep.min.age.minutes`); anything uncertain is kept. Orders go first, and a product that any
  remaining order still references is kept (if the orders can't be read, all products are kept). It logs ids and names only, never whole response bodies: an order holds the account email.
- Every response status a cleanup or sweep can get has a branch: deleted (info), already gone (info, checked by status
  **and** message), anything else (warning with id and status, counted as a failure). Check the status of a fetch
  before reading its body.
- A POST without a body still sets its content type (`ContentType.JSON`): REST Assured's default is a form charset
  (ISO-8859-1) that the e-commerce API rejects with 500.

## 18. Reporting

- `TestRunner` writes two reports: a single-file Cucumber report to `target/cucumber-reports/cucumber.html`, and the
  Reporting Labs report to `target/reporting-labs/index.html` (plugin `dev.reportinglabs.cucumber.ReportingLabsPlugin`).
- Every Feature has `@owner:Name` and `@feature:Name`; every scenario a priority (`@P0`–`@P4`) and a severity
  (`@critical`, `@major`, …). These are the Reporting Labs metadata shapes, the one exception to PascalCase tags.
- The Reporting Labs REST Assured add-on records every call (global filter). Personal data in its recordings is
  hidden only by `reporting-labs.maskKeys` (exact key names, e.g. `orderBy,userEmail`); tokens and passwords are
  masked by default, emails are not. Personal data never appears in any output: mask it where the output can mask a
  field, leave the body out where it can't.
- Reports are written only when `TestRunner` (or `mvn test`) runs. The green arrow in a `.feature` file uses
  IntelliJ's own Cucumber configuration and ignores `@CucumberOptions`.
- Never put real secrets in requests that are attached to the report: mask them first. The current `api.key` is
  the public demo key.
- A response that carries personal data (an email, a name, an address) is never logged in full: its API builds requests on `ecomStatusOnlyRequestSpecification()` (status line only). Decide per API, not per call.
  The masked config and request logger come from `maskedConfig()` and `maskedRequestLogging()`, never copied.

## Checklist before opening a pull request

- [ ] Compiles: Maven → Lifecycle → test-compile shows BUILD SUCCESS
- [ ] After opening the PR: every AI review comment is fixed or answered
- [ ] Tests run: TestRunner passes (the build reports SUCCESS even when tests fail, so check the results)
- [ ] No hard-coded settings, endpoints or secrets in Java code
- [ ] Assertions go through `Assertions` with a specific `Verify ...` description, expected first
- [ ] Feature steps and step definitions match exactly; no empty step bodies; every parameter used
- [ ] Logging through `Log`, no `System.out`
- [ ] Javadoc on every new class and public method (step definitions only when their behaviour isn't obvious)
- [ ] Imports optimized, Java code formatted
- [ ] No real personal data in code or feature files
- [ ] Only this topic's files staged
- [ ] Shared state through `TestContext` only: no `static` state, no `new PlaceApiStepDefinition()`
- [ ] A new or changed rule is applied to existing code too: search for the old pattern and fix every match
- [ ] After adding a tool or plugin, run it once and check `git status`: generated files go in `.gitignore`
- [ ] Every negative check can fail: a "no longer found" step fetches the id of the thing that was deleted
- [ ] Framework logic that the live API can't trigger (retries, failure paths, selection rules) has a unit test, and
  `RetryTest` and `OrphanSweepTest` pass
- [ ] `FeatureFileConventionsTest`, `ArchitectureConventionsTest` and `CodeStyleConventionsTest` pass
  (`mvn test "-Dtest=*ConventionsTest"`)
- [ ] After a run that calls the e-commerce API, no token, password or email appears in requestLogs.txt or
  `target/reporting-labs/index.html`; after adding or changing an API, add any new personal-data key to
  `reporting-labs.maskKeys` first

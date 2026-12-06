# CLAUDE.md — RestApiFramework

REST API test automation framework built with Java, REST Assured, Cucumber and Maven, for the Rahul Shetty
Academy Place API and e-commerce (Product and Order) API. Study project, committed step by step: each piece arrives through its own `feature/*`, `refactor/*`, `fix/*`, `docs/*` or `chore/*` branch and pull request, squash-merged.

- Coding standards: the `best-practices` skill (`.claude/skills/best-practices/SKILL.md`). Follow it for every
  POJO, utility, assertion, logger call, config value, endpoint, feature file or step definition.
- Reviews: `/test-review` (all tests and framework code) or `/test-review <file>`. Every pull request also gets it
  automatically on its changed files (`.github/workflows/ai-review.yml`).

## Rules for Claude (most important)

- **Never change code or files without my consent.** Show the proposed change (diff or full snippet) and explain
  why; edit only after I explicitly say yes.
- **Ask before running anything that calls the API.** It is a live public API, and calls create and delete real data.
- Never commit secrets or real personal data. The repository is public; test data must be clearly fake.
- Don't add or upgrade dependencies without asking.
- After a change, tell me how to verify it.
- When we make a decision, propose a line for the Decisions log below.

## Environment

- Java 11 or newer (logback-classic requires it), Maven, IntelliJ IDEA.
- Maven is on the PATH; IntelliJ's **Maven tool window → Lifecycle** works too. `pom.xml` compiles for Java 11
  (`maven.compiler.release`) with UTF-8 sources.
- Config (`Global.properties`, `secrets.properties`) and feature files are loaded from the classpath, so runs don't
  depend on the working folder.

## Commands

- Compile everything, including test code: `mvn test-compile` (should end with BUILD SUCCESS)
- Check code style: green arrow next to `CodeStyleConventionsTest`, or `mvn test "-Dtest=*ConventionsTest"` (all
  convention tests, no API)
- Run all scenarios: `mvn test`, or run `TestRunner` in IntelliJ (green arrow next to the class)
- Run by tag: `mvn test -Dcucumber.filter.tags="@AddPlace"`
- Run one scenario: green arrow next to it in the `.feature` file
- Quick report without Maven: open `target/cucumber-reports/cucumber.html` in a browser
- Reporting Labs report: open `target/reporting-labs/index.html` in a browser (after running `TestRunner`)
- What CI runs: `mvn test "-Dtest=*Test"` (unit and convention tests, no API); run it before pushing

## Layout

Folders are described by what they hold; most hold one class per API, named after it (`Place`, `Product`, `Order`).
`src/main/java` is the framework (what tests use); `src/test` is the tests (runner, steps, hooks, unit tests, and the
feature files and config they read).

Framework, `src/main/java/`:
- `Api/` one class per API (`<Name>Api`): builds unsent requests for steps and sends calls for hooks, with the
  session's token where needed; stateless, no assertions. Also `ApiClient` (sends the scenario's prepared request,
  stores the response, registers created ids for cleanup) and `LoginApi` (logs in once per run, caches the session)
- `ApiDataBuilder/` one Test Data Builder per API (`<Name>ApiDataBuilder`): payloads, custom or default
- `Assertion/Assertions` logging assertions: `assertEquals(description, expected, actual)`,
  `assertHttpStatus(response, code)` and its shortcuts `assertHttpOk` (200) and `assertHttpNotFound` (404),
  `assertNoViolations(description, violations)` (one violation per line); throws
  `AssertionError` itself, no test library
- `Cleanup/OrphanSweep` deletes test data that earlier runs left on the e-commerce API (see Gotchas); its selection
  rules are package-private for the unit tests
- `Context/` `TestContext` (per-scenario state, injected by cucumber-picocontainer) and `AuthSession` (immutable token
  and user id of the run's e-commerce session)
- `Logger/Log` shared logger: `logInformation`, `logWarning`, `logError`
- `Pojo/` request models: JSON via Jackson (snake_case keys mapped with `@JsonProperty`); `Product` is sent as
  multipart form fields
- `Resources/GlobalEnum` endpoints; create endpoints also declare their id path
- `Setup/` one class per API (`<Name>Setup`): creates setup data that hooks and steps share (build, send, register for
  cleanup, check, store the id in `TestContext`); injected like `TestContext`
- `Specification/Specifications` request specs `defaultRequestSpecification()` (Place), `loginRequestSpecification()`
  (unlogged), `ecomRequestSpecification()` (token masked; Product) and `ecomStatusOnlyRequestSpecification()` (token
  masked, response status only; Order), plus the response spec `defaultResponseSpecification()`
- `Utilities/` `ConfigReader` (settings and secrets, from the classpath), `ResponseUtils` (JSON helper), `Retry` and
  `ApiCall` (resend a failed cleanup call on 5xx or network errors)

Tests, `src/test/java/`:
- `cucumber/Options/TestRunner` JUnit runner: `classpath:features`, glue, `pretty`, Cucumber HTML and Reporting
  Labs plugins
- `StepDefinition/` one step class per API (`<Name>ApiStepDefinition`), plus `CommonStepDefinition` (http call,
  status, response body) and `LoginStepDefinition` (the "the user is logged in" step)
- `StepDefinition/Hooks/` one hook class per API (`<Name>Hooks`): `@Before("@Delete<Name>")` creates what the Delete
  scenario deletes; `@After` deletes everything the scenario created. `CommonHooks` holds hooks for the whole run:
  `@BeforeAll` runs the orphan sweep
- `Cleanup/OrphanSweepTest`, `Utilities/RetryTest` unit tests of framework code, in the same package as the class they
  test
- `Conventions/ArchitectureConventionsTest` architecture rules (ArchUnit): POJO setters chain, every `@Then` asserts,
  no `given()` in steps or hooks, Api classes never assert, `src/main` never depends on test code, no standard
  streams; `Conventions/ArchitectureCheck` imports the classes once and holds the custom conditions
- `Conventions/FeatureFileConventionsTest` convention tests of the feature files (5 rules: owner, feature and API
  tags; priority and severity; a Then step; action and run tags; allowed tags); `Conventions/FeatureFileReader` finds and parses the files and holds
  the tag rules (`ACTION_VERBS`, `RUN_TAGS`, `PRIORITY_TAGS`, `SEVERITY_TAGS`)
- `Conventions/CodeStyleConventionsTest` runs Checkstyle with `checkstyle.xml` on every `.java` file in `src/main/java`
  and `src/test/java`; `Conventions/CodeStyleCheck` finds the files, runs Checkstyle and collects the violations

Test files, `src/test/resources/`:
- `features/` one feature file per API (`<Name>Api.feature`)
- `Global.properties` (settings), `secrets.properties` (credentials, git-ignored; copy `secrets.properties.example`)
- `files/` (test files, e.g. the placeholder product image), `logback-test.xml` (log format and outputs),
  `reporting-labs.properties` (report title,
  BDD steps, `maskKeys`)

- `checkstyle.xml` (project root): the Checkstyle code-style rules, run by `CodeStyleConventionsTest`
- `.github/workflows/ci.yml`: CI, the unit and convention tests on every pull request into `main` (see Gotchas)
- `.github/workflows/ai-review.yml`: the AI review of every pull request (see Gotchas)
- `.github/pull_request_template.md`: the pull request description sections GitHub pre-fills

- Generated, never edit or commit: `target/`, `requestLogs.txt`, `reporting-labs.history.json` (Reporting Labs run
  history)

## Conventions (summary; the skill has the full detail)

- Methods and variables camelCase; constants and enum constants UPPER_SNAKE_CASE; properties keys
  dot-separated lowercase (`api.base.uri`); packages keep the existing PascalCase style.
- Settings only in `Global.properties`, read with `ConfigReader.getPropertiesValue`; endpoints only in `GlobalEnum`.
- Every request starts from `given().spec(defaultRequestSpecification())`; every response is checked with
  `.then().spec(defaultResponseSpecification())` (JSON content only; status codes are checked in the steps).
- Verify only through `Assertions` (`assertEquals`, `assertHttpStatus` and its shortcuts), expected before actual,
  with a specific `Verify ...` description.
- Log with `Log`; never `System.out`, never secrets.
- Javadoc on every class and public method; single-class imports; format Java files with Ctrl+Alt+L, never `.md` files.
- POJO fields camelCase; map snake_case JSON keys with `@JsonProperty("json_key")`.
- Feature files PascalCase, one per API area; tags PascalCase (`@PlaceApi`, `@AddPlace`, `@Smoke`), except the
  Reporting Labs metadata tags, which use the library's shapes: `@P0`–`@P4`, severity words (`@critical`, `@major`),
  `@owner:Name`, `@feature:Name`.
- Step definition annotations match the feature text exactly; unimplemented steps throw `PendingException`,
  never an empty body.
- Step definitions need Javadoc only when their behaviour isn't obvious from the step text.
- Checkstyle (`checkstyle.xml`) enforces imports, Javadoc, braces, empty blocks and the 120-character line limit;
  a violation fails `CodeStyleConventionsTest`.

## Gotchas

- A failing test or scenario fails the build (**BUILD FAILURE**); `pom.xml` has no `testFailureIgnore`. The reports
  are still written, because Reporting Labs and the Cucumber HTML report write them during the run. Don't add
  `testFailureIgnore` back: CI would then stay green when tests fail.
- CI (`.github/workflows/ci.yml`) runs `mvn -B test "-Dtest=*Test"` on Java 11 for every pull request into `main` and
  every push to `main`: the unit and convention tests only. `*Test` excludes `TestRunner`, so no scenario, secret
  or live API call runs in CI; run the scenarios locally before opening a pull request.
- `main`'s ruleset requires the check **Unit and convention tests** (the CI job's name) and resolved conversations,
  so a red check, or an unanswered AI review comment, blocks the merge. Renaming the job breaks the required check.
- A new unit or convention test class must end in `Test` (`*Test`), or CI never runs it.
- Cucumber links steps by exact text: changing a word in the feature (`succeed` → `succeeds`) without changing the
  annotation turns the step **undefined**.
- The HTTP-call step (in `CommonStepDefinition`) accepts any REST Assured `Method` (case-insensitive) and throws
  `IllegalArgumentException` for anything else.
- A failing `@Before` hook marks the scenario failed and skips all its steps; check the hook's log lines first.
- Step and hook classes get `TestContext` through their constructor; creating one with `new` gives a separate,
  empty context, and later steps see `null`.
- Feature files name endpoints as strings (`"ADD_PLACE"`) resolved with `GlobalEnum.valueOf(...)`. Renaming an
  enum constant also means updating those strings; IntelliJ's rename won't.
- The request specification is built once per run and cached, so every request logs to the same
  `requestLogs.txt`, which is overwritten at the start of each run.
- `getJsonPath` returns `null` for a missing JSON path (and logs a warning); a `null` in an assertion usually
  means a wrong path or an error response.
- `getPropertiesValue` returns `null` for a missing key (and logs a warning); check the key's spelling and case first.
- Created resources are cleaned up only if they are registered. `ApiClient` registers them automatically when the
  endpoint declares its id path in `GlobalEnum` (`ADD_PLACE(…, "place_id")`); a new create endpoint without an id
  path is never cleaned up. Setup hooks that call an `Api` class directly register with `testContext.addCreatedId(...)`.
- Cleanup log lines (`Cleanup: …`) appear after the last step; a `WARN | Cleanup: could not delete place` line
  means a place may have been left on the live API.
- Reports are written only when `TestRunner` (or `mvn test`) runs; the green arrow in a `.feature` file ignores
  `@CucumberOptions`, so no HTML or Reporting Labs report is produced.
- `@Before` hooks run before the `Background`: a setup hook that needs the e-commerce session gets it from
  `LoginApi.session()` itself, because the "the user is logged in" step has not run yet.
- The e-commerce API returns 201 for Create Product, and 400 with "Product not found" (not 404) for a missing product;
  the delete endpoint spells it "Product not foundd". Steps check status and message; cleanup uses `startsWith`.
- The `RequestLoggingFilter` blacklist masks the Authorization header in requestLogs.txt; removing it leaks the token.
  The `LogConfig` blacklist masks it wherever REST Assured's own logging runs (`log()`), a safeguard when debugging.
  Both e-commerce specs get them from `maskedConfig()` and `maskedRequestLogging()`; never build a masked spec without
  them. Reporting Labs masks the token itself.
- Order API responses hold the account email (`orderBy`), so `OrderApi` builds every request on
  `ecomStatusOnlyRequestSpecification()`: requestLogs.txt shows only `HTTP/1.1 200 OK` for order calls. That is
  intended; the steps still read the full response. Moving an order call back to `ecomRequestSpecification()` leaks
  the email into requestLogs.txt.
- A missing `secrets.properties`, or a blank key in it, stops the run with a clear error; copy
  `secrets.properties.example` and fill in a test account.
- The Order API returns 201 with the new id inside an array (`orders[0]`). It fetches by query parameter
  (`get-orders-details?id=…`) and deletes by path (`delete-order/{orderId}`); a missing order is 400 with
  "Order not found" on both.
- Cleanup order matters: an order references its product, so `OrderHooks` cleanup runs first (`@After(order = 20000)`).
  Two `@After` hooks with the default order run in no guaranteed order.
- The IntelliJ console can cut off the end of a run; the complete log is the newest file in `target/logs/`.

- Cleanup retries only server errors (5xx) and network errors (`IOException`), never 4xx. A non-JSON error page (e.g. an
  HTML 502) fails the shared response spec with an `AssertionError` before the status is seen, so it is not retried;
  the hook logs it as a warning.
- `cleanup.retry.attempts` must be at least 1 (`Retry` rejects 0, which would otherwise retry forever).
- "Kept product" depends on hook order: `OrderHooks` (`@After(order = 20000)`) must run before `ProductHooks` to leave
  the `markCleanupFailed` note. Removing that order breaks the protection silently.
- A `@Then` without an `Assertions` call, a POJO setter that doesn't return its class, `given()` in a step or hook,
  an assertion in an Api class, a test library in `src/main` or a `System.out` now fails `ArchitectureConventionsTest`.
  The framework rule reads `target/classes` only, so unit tests in the same packages may use JUnit.
- `RetryTest`, `OrphanSweepTest`, `FeatureFileConventionsTest`, `ArchitectureConventionsTest` and
  `CodeStyleConventionsTest` run without the API; `mvn test` runs them together with `TestRunner`.
- A new or changed tag fails `FeatureFileConventionsTest` until it fits the rules; the message lists what is allowed.
  A new API needs no change (`@feature:Cart` allows `@CartApi`, `@CreateCart`, …); a new verb goes in `ACTION_VERBS`,
  a new run tag in `RUN_TAGS`. `@normal` severity is not used on purpose. `@owner:`/`@feature:` are allowed on the
  Feature only, tags on `Examples:` blocks are reported (they would escape the "exactly one" counts), and a `Rule:`
  block stops the tests with an error, because its scenarios would otherwise go unchecked.
- Config and feature files are read from the build output (`target/test-classes`), which the build copies from
  `src/test/resources`. If an edit seems ignored, run Build → Rebuild Project.
- Framework code in `src/main/java` can't see test-scoped libraries (Cucumber, JUnit): code that needs them belongs in
  `src/test/java`. A compile error there after moving code means a framework class depends on test code.
- A unit test of framework code must keep the class's package (`src/test/java/Utilities` for `Utilities.Retry`), or it
  loses access to package-private methods.
- The orphan sweep (`CommonHooks`, `@BeforeAll`) deletes e-commerce data earlier runs left behind, before the first
  scenario. It deletes only products added by the test user whose name starts with `TEST_PRODUCT_PREFIX`
  ("Test Product"), orders of such products, and only when older than `sweep.min.age.minutes` (from the MongoDB id).
  Orders go first; a product that a remaining order still references (`productOrderedId`) is kept, and if the orders
  can't be read, all products are kept. It never fails the run (it catches `Exception | AssertionError`), and logs ids
  and names only (an order holds the account email). A product you create by hand with a "Test Product…" name will be swept after 30 minutes.
- `ProductApiDataBuilder.createProductPayload` throws `IllegalArgumentException` for a name without `TEST_PRODUCT_PREFIX`;
  the prefix is what lets the sweep recognise test data.
- `@BeforeAll` output belongs to no scenario, so the IntelliJ console shows the `Orphan sweep:` lines after the
  scenarios; the real order is in `target/logs/`.
- The Reporting Labs REST Assured add-on records every REST Assured call through a global filter, whatever the spec.
  Personal data is hidden only by `reporting-labs.maskKeys` (key-name substrings; tokens and passwords are masked by
  default, emails are not). A new field with personal data leaks into the report until its key is added there.
- The `@BeforeAll` login (orphan sweep) is never in the Reporting Labs report: no scenario is running yet. If that
  login fails, the first scenario logs in itself and the request is recorded, with `userEmail` masked by `maskKeys`.
- `@BeforeAll` can't be filtered by tags: a Place-only run still logs in to the e-commerce API and sweeps.
- An exception or error that escapes a `@BeforeAll` aborts the whole run. `AssertionError` is an `Error`, not an
  `Exception`, so `catch (Exception e)` doesn't stop it; catch `Exception | AssertionError`.
- The API stores whatever a client sends in an order's `productOrderedId` (a hand-made order holds a date there), so
  never trust its data: the sweep only ever keeps more because of a bad value, never deletes more.
- After changing compiler settings in `pom.xml`, run `mvn clean test-compile`. A plain build recompiles only changed
  files, so older classes keep the old settings (`Nothing to compile - all classes are up to date`).
- Get All Products is a POST without a body, so `ProductApi.getAllProducts` sets `ContentType.JSON`: without it REST
  Assured sends its default form charset (ISO-8859-1), which this API rejects with 500.
- Checkstyle runs as a convention test, not a Maven plugin, so style, feature-file and architecture violations are
  reported in the same run, and a violation fails `mvn test` and the CI check like any failing test.
- `CodeStyleCheck` reads the sources from `user.dir` (sources aren't on the classpath), so tests must start in the
  project root, as Maven and IntelliJ do. It reads `.java` files only (never `secrets.properties`), and it stops with
  an error if a source folder is missing or has no Java files.
- The Checkstyle engine stays on 10.x: 11.x and later need Java 17 to run, and the project builds on Java 11.
- `MissingJavadocMethod` checks a method by its effective scope: a `public` method of a package-private class counts
  as package scope and isn't checked. `@Test` and step methods are exempt (`allowedAnnotations`); hooks are not.
- `checkstyle.xml` is lowercase on purpose: Windows ignores case, Linux (CI) doesn't find `Checkstyle.xml`.
- Every pull request that changes `src/`, `pom.xml` or `checkstyle.xml` gets an AI review (`.github/workflows/ai-review.yml`):
  `/test-review` on the PR's changed files, posted by `github-actions[bot]` as inline comments plus one summary. It is
  advisory: AI findings vary between runs in grouping and wording, so the convention tests are the gate. Drafts are
  skipped, and a new push cancels the running review.
- The AI review needs the `CLAUDE_CODE_OAUTH_TOKEN` repository secret (Settings → Secrets and variables → Actions,
  created with `claude setup-token`); without it the job fails with "Environment variable validation failed". Each
  run uses the Claude subscription. Pull requests from forks get no secrets, so they get no review.
- The workflow passes `github_token`, so it runs from any branch and needs no Claude GitHub App. With the app's default
  login, the workflow file would have to exist unchanged on `main` first.
- The AI review reads CLAUDE.md and the skills from the PR's branch: a changed rule applies in CI only once pushed.

## Decisions log

Add one line per decision so future sessions keep it.

- 2026-10-28: Framework is committed step by step, one `feature/*` branch and pull request per piece.
- 2026-10-29: Logging uses SLF4J + Logback; assertions log PASS/FAIL through `Assertions.assertEquals`.
- 2026-10-29: Methods renamed to Java camelCase (`logInformation`, `assertEquals`, `getPropertiesValue`, ...).
- 2026-10-30: Enum constants use UPPER_SNAKE_CASE without an `API` suffix (`ADD_PLACE`).
- 2026-10-30: Properties keys are dot-separated lowercase (`api.base.uri`, `api.key`).
- 2026-10-30: Packages keep the existing PascalCase names (`Pojo`, `Resources`, `Assertion`, `Logger`).
- 2026-10-30: Created this CLAUDE.md and the `best-practices` and `test-review` skills.
- 2026-10-31: POJO fields are camelCase, mapped to snake_case JSON keys with `@JsonProperty` (`phoneNumber` → `phone_number`).
- 2026-11-03: Feature files are PascalCase, one per API area (`PlaceApi.feature`), kept in `src/test/java/Features` (moved to `src/test/resources/features` on 2026-11-21).
- 2026-11-03: Shared request/response specs are `defaultRequestSpecification()` and `defaultResponseSpecification()`
  in `Utils`; the response spec checks JSON content only, and status codes are verified in the steps.
- 2026-11-03: Within a branch, work is committed in small working steps (feature file → stubs → steps → outline).
- 2026-11-05: Step definitions are exempt from the Javadoc rule unless their behaviour isn't obvious from the step text.
- 2026-11-06: TestDataBuilder follows the Test Data Builder pattern: it owns payload defaults (`defaultAddPlacePayload`)
  as named fake constants; values move to JSON files only when scenarios need many variants.
- 2026-11-06: The HTTP-call step sends any method with RestAssured `request(Method, path)` instead of one branch per method.
- 2026-11-06: Scenario state lives in `Context.TestContext`, injected by cucumber-picocontainer into step and hook classes; a new instance per scenario.
- 2026-11-06: Setup calls outside the step flow go through `Api.PlaceApi`; the `@DeletePlace` hook creates the place each Delete scenario deletes.
- 2026-11-07: Status checks go through `Assertions.assertHttpStatus(response, code)` and assert the exact code from
  the API contract; `assertHttpOk` (200) and `assertHttpNotFound` (404) are named shortcuts.
- 2026-11-07: A scenario that changes data verifies the change with a follow-up GET (Add: the place is found;
  Delete: it is not found).
- 2026-11-07: Teardown uses resource tracking: places are registered in `TestContext` when created, and an untagged
  `@After` hook deletes them after every scenario. Cleanup never fails a scenario (200/404 info, anything else warns).
- 2026-11-07: Reporting uses Allure (2.x line, via `allure-bom`) with the `AllureRestAssured` filter on the shared
  request spec, plus Cucumber's single-file HTML report; the masterthought plugin and the JSON output are removed.
- 2026-11-09: Single-responsibility refactor: Utils split into `Specification/Specifications` (request/response specs),
  `Utilities/ConfigReader` (settings) and `Utilities/ResponseUtils` (JSON reading); helpers are final classes with static
  methods, used via static imports, never extended; TestDataBuilder → `ApiDataBuilder/PlaceApiDataBuilder` and
  StepDefinition → `PlaceApiStepDefinition`, one data builder and one step class per API.
- 2026-11-09: Branches are named `<type>/<short-name>` with type `feature`, `refactor`, `fix` or `chore`; one topic per branch.
- 2026-11-10: Create endpoints declare the JSON path of the new id in `GlobalEnum`; `ApiClient` registers created ids per endpoint in `TestContext` for cleanup,
  so shared code has no resource-specific conditions and features stay unchanged.
- 2026-11-10: Generic steps live in `CommonStepDefinition`; requests from steps go through `ApiClient`; step classes never call each other's step methods.
- 2026-11-14: E-commerce credentials live in the git-ignored `src/test/resources/secrets.properties` (with a committed
  `.example`), read only through `ConfigReader.getSecretValue`; never in `Global.properties`, code or logs.
- 2026-11-14: `LoginApi` logs in once per run and caches an immutable `AuthSession` in a static field; a deliberate,
  run-scoped exception to "no static state". Scenario state stays in `TestContext`. Its login response skips the
  shared response spec on purpose, so a failed login reports its status and which secrets to check instead of a
  content-type error.
- 2026-11-14: Three request specs: default (Place), login (no logging, it carries credentials) and e-commerce (logged,
  with the Authorization header masked by both a `RequestLoggingFilter` blacklist and a `LogConfig` blacklist).
- 2026-11-14: One hook class per API (`ProductHooks`); facts about an API's contract (e.g. `PRODUCT_NOT_FOUND_MESSAGE`)
  live in its Api class; status codes use the JDK's `HttpURLConnection` constants.
- 2026-11-14: Tests assert the API's actual contract (Create Product 201; missing product 400 + "Product not found")
  and document deviations from REST conventions in Gotchas.
- 2026-11-14: `/test-review` reports clean files in one table and ends with a summary and a verdict ("Ready for PR" /
  "Fix before PR"); praise in reviews is always specific, never generic.
- 2026-11-14: Hook classes live in `StepDefinition/Hooks/`, one per API (`PlaceHooks`, `ProductHooks`); a
  `CommonHooks` class is added only when the first cross-cutting hook is needed.
- 2026-11-17: Project layouts (README, CLAUDE.md, the best-practices skill) describe folders and their naming pattern
  (`<Name>Api`, `<Name>Hooks`), not every file; only one-of-a-kind files are listed. A new API changes no layout.
- 2026-11-17: Setup data that more than one hook or step needs is created by a class in `Setup/` (`ProductSetup`,
  `OrderSetup`), injected by PicoContainer; it builds, sends, registers for cleanup, asserts and stores the id in
  `TestContext`. Extracted at the third copy ("rule of three").
- 2026-11-17: A precondition the scenario is about stays a visible step (`Given a product exists in the store`);
  setup the reader doesn't need to see goes in a tagged hook (`@DeleteOrder`).
- 2026-11-17: Dependent resources are cleaned up first: `@After(order = 20000)` deletes orders before the default
  (10000) product cleanup.
- 2026-11-20: Cleanup deletes go through `Utilities/Retry`: a bounded retry for transient errors only (5xx and network
  errors), with `cleanup.retry.attempts` and `cleanup.retry.delay.ms` in `Global.properties`. The pause between tries
  is the only allowed `Thread.sleep`.
- 2026-11-20: A parent is never deleted while its child still exists: when an order can't be deleted, the scenario's
  products are kept and logged (`TestContext.markCleanupFailed`).
- 2026-11-20: Framework logic that the live API can't trigger (retries, failure paths) gets JUnit unit tests with fake
  responses (`ResponseBuilder`), in the same package as the class they test (`Utilities/RetryTest`), so they can reach
  package-private methods. Revisited on 2026-11-21: with framework code in `src/main/java`, unit tests stay in the same
  package under `src/test/java`.
- 2026-11-21: Every Api class (Place, Product, Order) builds the unsent requests its steps use (`getPlaceRequest`); steps
  never call `given()` themselves, so a request is built in one place.
- 2026-11-21: Framework code lives in `src/main/java` and tests in `src/test`; the framework grew reusable parts and its
  own unit tests, which made the split worth it. Package names stayed the same, so no imports changed.
- 2026-11-21: Non-Java test files live in `src/test/resources` and are loaded from the classpath: config
  (`Global.properties`, git-ignored `secrets.properties`) and feature files (`features/`, `classpath:features`).
- 2026-11-21: Framework code depends on no test library: `Assertions` throws `AssertionError` itself, so the framework
  works under any test runner. Libraries the framework uses have the default scope; only Cucumber and Allure Cucumber
  stay `test`.
- 2026-11-24: Leftover test data is removed by an orphan sweep (`Cleanup/OrphanSweep`), run once per run by
  `CommonHooks` `@BeforeAll` (the first cross-cutting hook). It deletes only what is certainly ours: owner and
  `TEST_PRODUCT_PREFIX` for products, prefix for orders, and age at least `sweep.min.age.minutes`; anything uncertain
  is kept. Orders first, products only if every order is gone; it never fails the run.
- 2026-11-24: Test products carry the `TEST_PRODUCT_PREFIX` name prefix, enforced by the data builder, so test data is
  recognisable without a separate registry.
- 2026-11-24: A `try` covers only the call whose failure its `catch` message describes; a hook that must never fail the
  run catches everything around the call that can fail, and nothing more.
- 2026-11-25: The orphan sweep's product rule is "never delete a product that a remaining order references" (replaces
  "products only if every order is gone"): every order still there after the order pass protects its product, and an
  unreadable order list keeps all products. A `@BeforeAll` catches `Exception | AssertionError`.
- 2026-11-25: Responses that carry personal data are logged by status only and never attached to Allure
  (`ecomStatusOnlyRequestSpecification()`, used by the whole Order API, whose responses hold the account email). One
  rule per API instead of per call, so a response that later gains personal data is already covered. Allure can't mask
  a single field, so it is left out for those calls.
- 2026-11-25: `pom.xml` sets `maven.compiler.release` 11 (which also rejects JDK APIs newer than Java 11) and UTF-8
  sources; build plugins (compiler, surefire) have pinned versions, so every machine builds the same way.
- 2026-11-25: Reporting Labs is added next to Allure (Cucumber plugin in `TestRunner`, REST Assured add-on with its
  global recorder, test scope). Personal data never appears in any output: Reporting Labs can mask single fields, so it
  records every call with `maskKeys=orderBy,userEmail`; `requestLogs.txt` and Allure can't, so Order bodies stay out of
  them. Allure is to be removed in its own PR once Reporting Labs has proven itself over a few runs.
- 2026-11-25: Scenarios carry Reporting Labs metadata tags: `@owner` and `@feature` on each Feature; `@P1 @critical` on
  create and `@P2 @major` on delete scenarios. They are the one exception to PascalCase tags.
- 2026-11-26: Allure is removed: Reporting Labs is the report (one file, every API call with personal data masked,
  history across runs, no CLI or server), and Cucumber's single-file HTML report stays as a quick overview. The
  `LogConfig` masking stays as a safeguard for REST Assured's own `log()`. Earlier Allure decisions are kept as history.
- 2026-11-28: Feature files are checked by convention tests (`Conventions/FeatureFileConventionsTest`, Gherkin
  parser, no API), so the tag and step rules are enforced in `mvn test` and later in CI, not only in review. Allowed
  tags are derived from the `@feature:` value (API tag and `@<Verb><Feature>` action tags) instead of a list of every
  tag; only verbs, run tags, priorities and severities are listed. Violations are reported all at once through
  `Assertions.assertNoViolations`.
- 2026-11-28: Code-structure rules are enforced by ArchUnit (`Conventions/ArchitectureConventionsTest`, core artifact
  only, test scope): violations are reported through `Assertions.assertNoViolations` like every other check, and the
  classes are imported once without JARs or JDK classes. "Every Then asserts" looks one level deep: the step itself or
  a method of its own class.
- 2026-11-28: A test class holds only its tests; helpers live in a package-private class beside it, named after what
  it does (`FeatureFileReader`, `ArchitectureCheck`), never `…Helper`.
- 2026-11-29: Code style is enforced by Checkstyle 10.26.1 run from a convention test
  (`Conventions/CodeStyleConventionsTest`, engine in test scope), not the Maven plugin: style, feature-file and
  architecture violations are all reported in one run through `assertNoViolations`, instead of the first failing check
  hiding the rest. `checkstyle.xml` lives in the project root; it stays on 10.x to keep Java 11 builds. `PackageName` is
  left out (packages are PascalCase); `EmptyCatchBlock` is on. Every rule was proven to fail with a throwaway probe class.
- 2026-12-02: "Not found" checks live in the Api class of their API (`OrderApi.isOrderNotFound`,
  `ProductApi.isProductNotFound`), like the not-found messages they read; hooks and the orphan sweep call them
  instead of keeping their own copies.
- 2026-12-02: `Conventions/CodeStyleCheck` reading the sources from `user.dir` is the one exception to "never build a
  path from `user.dir`": source files aren't on the classpath. It stops with a clear error when the tests don't start
  in the project root.
- 2026-12-05: Every pull request gets an AI review (`.github/workflows/ai-review.yml`: `anthropics/claude-code-action`
  running `/test-review` on the changed files), posted as inline comments, so the review evidence comes from the PR's
  own commit instead of a screenshot. It is advisory; the deterministic convention tests are the gate. `test-review`
  gives no score, only the counts per severity and the verdict, which are defined by rule. Tried on a demo PR with 8
  planted issues: all 8 found, about 1 minute per run.
- 2026-12-06: Pull requests are squash-merged (the only merge option on GitHub; the remote branch is deleted
  automatically), so `main` has one commit per pull request; local branches are deleted with `git branch -D`. Pull
  request descriptions use Summary, Why, Changes, How to verify and Notes, pre-filled from
  `.github/pull_request_template.md`. `docs/*` joins the branch types.
- 2026-12-06: CI (`.github/workflows/ci.yml`) runs the unit and convention tests (`mvn -B test "-Dtest=*Test"`, Java 11)
  on every pull request into `main`, and `main`'s ruleset requires that check. The live scenarios stay out of CI
  (they need secrets and create real data on a public API). `testFailureIgnore` is removed, so a failing test fails
  the build everywhere: its original reason, report plugins running after the test phase, no longer exists. Proven
  on PR #37: an invalid tag turned the check red and blocked the merge.

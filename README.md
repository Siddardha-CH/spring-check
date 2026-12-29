# Spring Check

[![Good first issues](https://img.shields.io/github/issues/Siddardha-CH/spring-check/good%20first%20issue?label=good%20first%20issues&color=7057ff)](https://github.com/Siddardha-CH/spring-check/labels/good%20first%20issue)
[![Contributors](https://img.shields.io/github/contributors/Siddardha-CH/spring-check)](https://github.com/Siddardha-CH/spring-check/graphs/contributors)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue)](LICENSE)

Finds common beginner mistakes in Spring Boot projects and shows them on your pull request.

It is plain Java with no libraries, and it needs no API key. Your code is never sent anywhere.

## What it finds

| Rule | The mistake |
|---|---|
| [`hardcoded-secret`](docs/rules.md#hardcoded-secret) | A password, secret, token or API key written in `application.properties` or `application.yml` |
| [`field-injection`](docs/rules.md#field-injection) | `@Autowired` on a field instead of a constructor |
| [`private-transactional`](docs/rules.md#private-transactional) | `@Transactional` on a `private` method, which Spring ignores |
| [`private-async`](docs/rules.md#private-async) | `@Async` on a `private` method, which Spring ignores |
| [`missing-valid`](docs/rules.md#missing-valid) | `@RequestBody` without `@Valid` or `@Validated`, so validation annotations are skipped |
| [`request-mapping-any-method`](docs/rules.md#request-mapping-any-method) | `@RequestMapping` on a method without `method`, which accepts GET, POST, DELETE and the rest |
| [`system-out`](docs/rules.md#system-out) | `System.out.println` instead of a logger |
| [`enable-web-mvc`](docs/rules.md#enable-web-mvc) | `@EnableWebMvc` takes over Spring Boot MVC auto-configuration; keep `WebMvcConfigurer` without the annotation to customize MVC |
| [`open-requests`](docs/rules.md#open-requests) | `.anyRequest().permitAll()` leaving unmatched endpoints open to everyone |
| [`empty-catch`](docs/rules.md#empty-catch) | An empty catch block that silently ignores an exception |
| `catch-throwable` | `catch (Throwable t)`, which also catches `OutOfMemoryError` and `StackOverflowError` |
| [`plain-text-passwords`](docs/rules.md#plain-text-passwords) | `NoOpPasswordEncoder`, which stores passwords in plain text instead of hashing them 
| [`error-stacktrace`](docs/rules.md#error-stacktrace) | `server.error.include-stacktrace=always`, which sends stack traces to anyone who triggers an error |
| [`print-stack-trace`](docs/rules.md#print-stack-trace) | `e.printStackTrace()`, which skips the logger so errors are easy to miss in production |
| `eager-collection` | `fetch = FetchType.EAGER` on a `@OneToMany` or `@ManyToMany` collection, loaded on every read |
| [`exception-without-cause`](docs/rules.md#exception-without-cause) | Throwing a new exception with only `e.getMessage()` loses the original stack trace |
| [`sql-concatenation`](docs/rules.md#sql-concatenation) | SQL built by adding a value to a string in the first argument of a call such as `queryForList` or `createQuery`, which lets user input change the query. A constant such as `TABLE_NAME` is flagged too. Not checked: calls that span several lines (including text blocks), and SQL built in a variable before the call |
| [`transactional-self-call`](docs/rules.md#transactional-self-call) | A `@Transactional` method called from inside its own class (`save(x)` or `this.save(x)`), which skips the proxy so no transaction starts. Misses calls when the name is overloaded or declared in two classes in one file, since it skips those names |
| [`open-cors`](docs/rules.md#open-cors) | `@CrossOrigin` with no origin, or with `*`, letting any website call the API |
| `object-mapper-in-method` | `new ObjectMapper()` inside a method, rebuilt on every call instead of injecting the configured bean |
| [`h2-console`](docs/rules.md#h2-console) | `spring.h2.console.enabled=true`, which serves a web page that can run any SQL on the database |
| [`actuator-show-values`](docs/rules.md#actuator-show-values) | Actuator `env` or `configprops` set to show the values of secrets to everyone |
| [`open-in-view`](docs/rules.md#open-in-view) | `spring.jpa.open-in-view=true`, which keeps a database connection open for the whole web request |
| `circular-references` | `spring.main.allow-circular-references=true`, which can hide bean dependency cycles; checks single-line properties and ordinary unquoted nested/dotted YAML keys, not a full YAML parser |
| [`bean-overriding`](docs/rules.md#bean-overriding) | `spring.main.allow-bean-definition-overriding=true` in `.properties` files, which can hide duplicate bean names |
| [`database-without-ssl`](docs/rules.md#database-without-ssl) | A database URL with SSL turned off (`ssl=false` or `sslmode=disable`), so traffic to the database is not encrypted |
| `debug-logging` | `logging.level.root=DEBUG` or `TRACE`, which floods the logs in production |
| `data-on-entity` | Lombok `@Data` on an `@Entity`, so equals, hashCode and toString use every field and can load lazy collections or loop forever |
| `show-sql` | `spring.jpa.show-sql=true`, which prints SQL statements to the console |
| `static-date-format` | A `static` `SimpleDateFormat` or `DateFormat` field, which is not thread-safe; use `DateTimeFormatter` instead |
| `thread-sleep` | Detects blocking Thread.sleep and TimeUnit.sleep calls in application code while excluding test files and comments. |
| [`permit-all-paths`](docs/rules.md#permit-all-paths) | `.requestMatchers("/**").permitAll()` or `.antMatchers("/**").permitAll()`, which lets everyone reach every endpoint without logging in |
| [`open-actuator`](docs/rules.md#open-actuator) | `management.endpoints.web.exposure.include=*`, which exposes every Actuator web endpoint and can reveal internal application information |
| `system-exit` | `System.exit(...)` in application code, which stops the whole JVM and skips Spring's shutdown hooks |
| `private-cacheable` | `@Cacheable`, `@CachePut` or `@CacheEvict` on a `private` method, which Spring's cache proxy silently ignores |
| [`weak-hash`](docs/rules.md#weak-hash) | `MessageDigest.getInstance` with `MD5` or `SHA-1`, which are broken hash algorithms; use `SHA-256` or stronger |
| `error-message` | `server.error.include-message=always`, which sends exception messages to every client |
| `static-value` | `@Value` on a `static` field, which Spring does not inject so it stays `null` or `0` |
| `unlimited-upload` | `spring.servlet.multipart.max-file-size=-1` or `max-request-size=-1`, which lets anyone upload a file of any size |
| `secret-in-log` | A password, secret or token variable passed to a log call, so the value ends up in log files |
| `autowired-static` | `@Autowired` on a `static` field, which Spring does not inject |
| [`headers-disabled`](docs/rules.md#headers-disabled) | `http.headers().disable()` or `http.headers(headers -> headers.disable())`, which turns off Spring Security's default security headers such as `X-Frame-Options` and `X-Content-Type-Options` |
| [`swagger-in-prod`](docs/rules.md#swagger-in-prod) | `springdoc.swagger-ui.enabled=true` in `application-prod.properties`, which lets anyone list and try every endpoint |
| `profile-in-profile-file` | `spring.profiles.active` in a profile-specific configuration file, which prevents Spring Boot from starting |
| [`optional-primitive-param`](docs/rules.md#optional-primitive-param) | `@RequestParam(required = false)` on a primitive type, which fails when the parameter is missing |
| [`health-details`](docs/rules.md#health-details) | `management.endpoint.health.show-details=always`, which shows health details to everyone |
| [`csrf-disabled`](docs/rules.md#csrf-disabled) | CSRF protection turned off with `csrf().disable()`, so another site can make a logged-in user's browser send requests |
| [`optional-field`](docs/rules.md#optional-field) | `Optional` used as a field or a method parameter, where it is not `Serializable` and forces callers to wrap values |
| [`final-transactional`](docs/rules.md#final-transactional) | `@Transactional` on a `final` method, which Spring ignores |
| [`readonly-write`](docs/rules.md#readonly-write) | A potential write method annotated with `@Transactional(readOnly = true)`, which may prevent changes from being flushed |
| [`weak-bcrypt`](docs/rules.md#weak-bcrypt) | `new BCryptPasswordEncoder(...)` with a strength below 10 (excluding `-1`, which uses the default). |
| [`insecure-random`](docs/rules.md#insecure-random) | `java.util.Random` used for a token, OTP or password, which can be guessed; use `SecureRandom` instead |
| `cacheable-void` | `@Cacheable` on a `void` method, which has no result to cache, so Spring stores `null` and skips the method for the same arguments |
| `tls-checks-off` | TLS certificate checks turned off with `InsecureTrustManagerFactory`, `NoopHostnameVerifier` or `TrustAllStrategy`, so anyone on the network can pretend to be the other server |
| [`insecure-session-cookie`](docs/rules.md#insecure-session-cookie) | `server.servlet.session.cookie.secure=false`, so the browser also sends the session cookie over plain http |
| [`cookie-http-only-off`](docs/rules.md#cookie-http-only-off) | `server.servlet.session.cookie.http-only=false`, which lets JavaScript read the session cookie |
| `format-in-log` | `String.format(...)` inside a log call, which formats the message by hand even when that log level is off; use the logger's `{}` placeholders instead |
| `cached-thread-pool` | `Executors.newCachedThreadPool()` creates an unbounded thread pool; use a fixed thread pool or a `ThreadPoolTaskExecutor` with a maximum size |
| `query-without-modifying` | A Spring Data JPA `@Query` that runs `UPDATE`, `DELETE` or `INSERT` without `@Modifying`, which fails when called |
| `plain-http-url` | Detects external HTTP URLs in Java string literals. |
| `jackson-default-typing` | Jackson `enableDefaultTyping()` or `activateDefaultTyping` with `LaissezFaireSubTypeValidator`, which lets outside JSON choose the class to create; use a `BasicPolymorphicTypeValidator` or `@JsonTypeInfo` instead |

A default value counts too: `${API_KEY:my-real-key}` still puts the key in your repo.

## Use it on GitHub

Create `.github/workflows/spring-check.yml` in your project:

```yaml
name: Spring Check
on: [push, pull_request]
permissions:
  contents: read
jobs:
  check:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - uses: Siddardha-CH/spring-check@v0.5.0
```

If your Spring project is in a subfolder, add its path:

```yaml
      - uses: Siddardha-CH/spring-check@v0.5.0
        with:
          path: backend
```

The check fails if it finds a problem.

### Reporting without failing

To report problems without failing the build, set `fail-on-problems` to `false` (it defaults to `true`):

```yaml
      - uses: Siddardha-CH/spring-check@v0.5.0
        with:
          fail-on-problems: false
```

Pinning a release tag like `@v0.2.0` keeps new rules from failing your build until you choose to update. See the [changelog](CHANGELOG.md) for what each release adds.

## Use it on your computer

You need Java 17 or later.

```bash
git clone https://github.com/Siddardha-CH/spring-check.git
cd spring-check
javac -d out src/springcheck/*.java
java -cp out springcheck.Main ../my-project
```

Example output:

```
src/main/resources/application.properties:6 [hardcoded-secret] spring.datasource.password has its value in the file. Read it from an environment variable, like ${MY_SECRET}.
1 problem(s) found
```

### Check only changed files

```bash
java -cp out springcheck.Main --changed-since origin/main ../my-project
```

The ref belongs to the project being checked. This checks whole files that differ from the ref, including staged and unstaged edits, plus untracked files that Git does not ignore. Deleted files are skipped. Use `HEAD` for local edits only. A missing Git executable, missing ref or folder outside a repository gives exit code 2.

For pull requests, fetch the base branch and pass its ref to the Action. This input needs v0.5.0 or later.

```yaml
      - uses: actions/checkout@v7
        with:
          fetch-depth: 0
      - uses: Siddardha-CH/spring-check@v0.5.0
        with:
          changed-since: origin/${{ github.base_ref }}
```

To list all available rules in alphabetical order without scanning any files:

```bash
java -cp out springcheck.Main --list-rules
```

To print the version without scanning any files:

```bash
java -cp out springcheck.Main --version
```

## JSON output

Add `--format json` to print the problems as one JSON array, for editors and scripts:

```bash
java -cp out springcheck.Main --format json ../my-project
```

```json
[
  {"file": "src/main/resources/application.properties", "line": 6, "rule": "hardcoded-secret", "message": "..."}
]
```

Stdout holds only the array. The per-rule counts and the summary line go to stderr. The exit code is the same as the text format: 1 when problems are found, 0 when none are. GitHub annotations are printed only in the text format. `--format text` is the same as no flag, and `--list-rules --format json` prints the rule names as a JSON array. An unknown format prints an error and exits with code 2.

## SARIF for GitHub code scanning

`--format sarif` prints a [SARIF 2.1.0](https://docs.github.com/en/code-security/code-scanning/integrating-with-code-scanning/sarif-support-for-code-scanning) file. GitHub code scanning shows its problems under **Security → Code scanning** and on pull requests. The Action above does not write SARIF, so this workflow runs the tool directly. Run it from the repository root, so that each path in the file is relative to the repository. For a Spring project in a subfolder, replace `.` with that folder, such as `backend`.

```yaml
name: Spring Check SARIF
on: [push, pull_request]
permissions:
  contents: read
  security-events: write
jobs:
  check:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with:
          distribution: temurin
          java-version: 17
      - name: Get Spring Check
        run: git clone --depth 1 --branch v0.5.0 https://github.com/Siddardha-CH/spring-check.git "$RUNNER_TEMP/spring-check"
      - name: Compile Spring Check
        run: javac -d "$RUNNER_TEMP/classes" "$RUNNER_TEMP"/spring-check/src/springcheck/*.java
      - name: Run Spring Check
        run: java -cp "$RUNNER_TEMP/classes" springcheck.Main --format sarif . > spring-check.sarif
      - name: Upload to code scanning
        if: always()
        uses: github/codeql-action/upload-sarif@v4
        with:
          sarif_file: spring-check.sarif
```

The run step fails when problems are found, as the Action does. The upload step still runs, so the alerts appear anyway. As with JSON, stdout holds only the file and the counts go to stderr. `--list-rules` does not take `--format sarif`; that combination prints an error and exits with code 2. Code scanning must be enabled for the repository. The workflow clones the v0.5.0 tag; `--format sarif` needs v0.3.0 or later. Pull requests from forks get a read-only token, so the upload cannot write their alerts.

## Ignoring a line

Add `spring-check:ignore` in a comment on the same line to skip a known exception:

```java
System.out.println("Starting"); // spring-check:ignore
```

```properties
app.demo.password=demo # spring-check:ignore
```

To ignore a whole file, put a standalone `spring-check:ignore-file` comment on one
of its first ten lines (including blank lines). No rules report problems in that
file; other files are still checked. For Java:

```java
// spring-check:ignore-file
```

For properties and YAML:

```properties
# spring-check:ignore-file
```

A marker after line 10 has no effect.

## Turning rules off for a project

To turn rules off for a whole project, add a file named `.spring-check` in the folder you check:

```
# rules this project does not use
disable=system-out,field-injection
```

The listed rules do not run. Several `disable=` lines add up. Spaces around `=` and commas are fine, and blank lines and lines starting with `#` are ignored. A comment must be on its own line. An unknown rule name, or any line that is not `disable=...`, stops the run with a message and exit code 2, so a typo cannot quietly leave a rule on. Rule names are listed by `--list-rules`. If you give a single file instead of a folder, no `.spring-check` is read.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | No problems found |
| 1 | Problems found |
| 2 | Bad input, such as a folder that does not exist |

## Limits

Spring Check reads your code line by line, so it can miss problems or flag something that is fine. It is a helper, not a security scanner. If you find a wrong result, please open an issue.

## Contributing

Beginners are welcome. Each rule is one small Java class, so adding one makes a good first pull request. Start with [CONTRIBUTING.md](CONTRIBUTING.md).

1. Pick an open [good first issue](https://github.com/Siddardha-CH/spring-check/labels/good%20first%20issue). Each one says what should and should not be found.
2. Comment on it to claim it, and it will be assigned to you.
3. Copy an existing rule, add your tests, and open a pull request.

Thank you to everyone who has contributed:

<a href="https://github.com/Siddardha-CH/spring-check/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=Siddardha-CH/spring-check" alt="Contributors to spring-check" />
</a>

Built with help from Claude. Licensed under [MIT](LICENSE).

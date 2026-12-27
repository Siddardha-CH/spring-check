# Fixing Spring Check findings

Each example shows a small change that addresses the named finding, not a complete application. Java snippets assume the usual Spring, Jakarta Validation, and SLF4J imports. Configuration snippets belong in `application.properties` unless otherwise noted.

## hardcoded-secret

Putting a credential in configuration can expose it to anyone who can read the repository or its history.

**Before**

```properties
spring.datasource.password=example-password
```

**After**

```properties
spring.datasource.password=${DB_PASSWORD}
```

Supply `DB_PASSWORD` from the deployment environment or a secret manager. Do not put the real value in a placeholder default, either. If a real credential was committed, rotate it.

## field-injection

Field injection hides a required dependency, so constructing the class outside Spring can leave the field unset.

**Before**

```java
@Service
class UserService {
    @Autowired
    private UserRepository repository;
}
```

**After**

```java
@Service
class UserService {
    private final UserRepository repository;

    UserService(UserRepository repository) {
        this.repository = repository;
    }
}
```

Spring injects a bean's single constructor automatically, and a unit test can pass a test repository directly.

## private-transactional

With Spring's default proxy-based transactions, a private annotated method is not intercepted and may run without the intended transaction.

**Before**

```java
@Service
class OrderService {
    @Transactional
    private void save(Order order) {
        repository.save(order);
    }
}
```

**After**

```java
@Service
class OrderService {
    @Transactional
    public void save(Order order) {
        repository.save(order);
    }
}
```

Call the public method through the injected Spring bean, rather than through a same-class call. If the caller is in the same class, move the transactional operation to a separate injected bean.

## private-async

A private method annotated with `@Async` cannot be intercepted by the usual Spring proxy, so its work may block the caller.

**Before**

```java
@Service
class MailService {
    @Async
    private void sendEmail(String to) {
        mailer.send(to);
    }
}
```

**After**

```java
@Service
class MailService {
    @Async
    public void sendEmail(String to) {
        mailer.send(to);
    }
}
```

Enable async processing with `@EnableAsync` and invoke the public method through an injected Spring bean. Self-invocation still bypasses the proxy.

## missing-valid

Without validation on the request body, constraints such as `@NotBlank` on the DTO are not automatically enforced by the controller.

**Before**

```java
@PostMapping("/users")
public User create(@RequestBody CreateUserRequest request) {
    return userService.create(request);
}
```

**After**

```java
@PostMapping("/users")
public User create(@Valid @RequestBody CreateUserRequest request) {
    return userService.create(request);
}
```

Use a validation provider (for example, Spring Boot's validation starter) and define constraints on the request DTO.

## request-mapping-any-method

A method-level mapping without an HTTP method restriction can route unexpected request methods to the same handler.

**Before**

```java
@RequestMapping("/users")
public List<User> users() {
    return userService.findAll();
}
```

**After**

```java
@GetMapping("/users")
public List<User> users() {
    return userService.findAll();
}
```

Choose the method matching the operation, or give `@RequestMapping` an explicit `method` value. A class-level path prefix does not by itself need a method restriction.

## system-out

Writing directly to standard output or error bypasses application logging configuration, including levels and structured formatting.

**Before**

```java
System.out.println("Saved user " + userId);
```

**After**

```java
log.info("Saved user {}", userId);
```

Use a logger such as SLF4J's `Logger`, initialized for the containing class.

## open-requests

A permissive default authorization rule lets unauthenticated clients reach every endpoint not matched by an earlier rule.

**Before**

```java
http.authorizeHttpRequests(auth -> auth
    .requestMatchers("/login", "/public/**").permitAll()
    .anyRequest().permitAll());
```

**After**

```java
http.authorizeHttpRequests(auth -> auth
    .requestMatchers("/login", "/public/**").permitAll()
    .anyRequest().authenticated());
```

Explicitly authorize only the intended public routes, and apply role or permission requirements to protected routes where needed.

## empty-catch

An empty catch block silently discards an error, which can leave the caller believing an operation succeeded.

**Before**

```java
try {
    repository.save(user);
} catch (RuntimeException e) {
}
```

**After**

```java
try {
    repository.save(user);
} catch (RuntimeException e) {
    log.error("Could not save user", e);
    throw e;
}
```

Choose an appropriate recovery action or propagate the exception; logging alone may not be sufficient. Avoid logging sensitive information.

## error-stacktrace

Always including stack traces in HTTP error responses can expose internal class names, code paths, and other implementation details to clients.

**Before**

```properties
server.error.include-stacktrace=always
```

**After**

```properties
server.error.include-stacktrace=never
```

Keep detailed diagnostics in restricted server logs rather than public error responses.

## print-stack-trace

Printing an exception directly to standard error bypasses normal application logging, making failures harder to trace and filter.

**Before**

```java
try {
    repository.save(user);
} catch (RuntimeException e) {
    e.printStackTrace();
}
```

**After**

```java
try {
    repository.save(user);
} catch (RuntimeException e) {
    log.error("Could not save user", e);
    throw e;
}
```

Use the exception as the final logger argument so the stack trace is retained in server logs, and propagate the failure if the caller must know about it.

## exception-without-cause

Wrapping an exception with just its message discards the original cause. Pass the caught exception to a constructor that accepts a cause so the stack trace includes the original failure.

```java
// Before
throw new IllegalStateException(e.getMessage());

// After
throw new IllegalStateException("Could not read the file", e);
```

This line-based check looks for a single argument of the form `e.getMessage()` outside `src/test/`. It does not resolve types or match calls split across lines.

## sql-concatenation

Adding a value to a SQL string lets the value change the query, so a user can read or change rows they should not reach.

**Before**

```java
jdbcTemplate.queryForList("select * from users where name = '" + name + "'");
```

**After**

```java
jdbcTemplate.queryForList("select * from users where name = ?", name);
```

Pass values as parameters (`?` or `:name`), and the driver keeps them apart from the SQL. Parameters cannot name a table or column, so pick those from a fixed list in your code rather than from user input.

## transactional-self-call

Spring adds transactions through a proxy around the bean. A call from inside the same class goes straight to the method, so the proxy never sees it and no transaction starts.

**Before**

```java
@Service
public class OrderService {
    public void importAll(List<Row> rows) {
        for (Row row : rows) {
            saveOne(row); // no transaction
        }
    }

    @Transactional
    public void saveOne(Row row) {
        // ...
    }
}
```

**After**

```java
@Service
public class OrderService {
    private final RowWriter rowWriter;

    public OrderService(RowWriter rowWriter) {
        this.rowWriter = rowWriter;
    }

    public void importAll(List<Row> rows) {
        for (Row row : rows) {
            rowWriter.saveOne(row);
        }
    }
}

@Service
public class RowWriter {
    @Transactional
    public void saveOne(Row row) {
        // ...
    }
}
```

Move the `@Transactional` method to another bean and call it through an injected reference, so the call goes through the proxy.

What it misses: the rule matches calls by name, so it skips a name that is declared more than once in the file (overloads, or the same name in two classes). It flags `name(` and `this.name(` only, not calls on other objects, and it does not mark every method when the class itself has `@Transactional`. A call from inside another `@Transactional` method is still flagged. That call often joins the caller's transaction, but a setting such as `propagation = REQUIRES_NEW` on the called method does not apply, so it is worth checking.

## h2-console

The H2 console is a web page that can run any SQL on the database. It is handy on a laptop, but if it is left on in a profile that reaches a server, anyone who finds `/h2-console` can read or delete the data. With `web-allow-others=true` it also accepts connections from other machines.

**Before**

```properties
spring.h2.console.enabled=true
spring.h2.console.settings.web-allow-others=true
```

**After**

```properties
spring.h2.console.enabled=false
```

Keep the console for local development only, and turn it off in every profile that reaches a server. This rule checks `.properties` files; YAML can come in a later issue.


## open-cors

`@CrossOrigin` with no origin, or with `*`, lets any website call the API from a visitor's browser. Name the origins you trust instead.

**Before**

```java
@CrossOrigin
@CrossOrigin(origins = "*")
```

**After**

```java
@CrossOrigin(origins = "https://example.com")
```

This rule checks `.java` files. Other arguments, such as `allowedHeaders = "*"`, are fine next to a named origin.

## actuator-show-values

The actuator `env` and `configprops` endpoints mask sensitive values by default. Setting `show-values` to `ALWAYS` prints passwords and tokens in plain text to anyone who can reach the endpoint.

**Before**

```properties
management.endpoint.env.show-values=ALWAYS
```

**After**

```properties
management.endpoint.env.show-values=WHEN_AUTHORIZED
```

Use `WHEN_AUTHORIZED` only if the endpoint is secured, or remove the setting so values stay masked. The same applies to `management.endpoint.configprops.show-values`.
This rule only flags `ALWAYS`; `WHEN_AUTHORIZED` and `NEVER` are not flagged.

## open-in-view

`spring.jpa.open-in-view=true` keeps a database connection open for the whole web request, including while the view or JSON is written. Under load this runs out of connections, and lazy loading in the view hides slow queries. Spring Boot even logs a warning about it.

**Before**

```properties
spring.jpa.open-in-view=true
```

**After**

```properties
spring.jpa.open-in-view=false
```

Fetch what the view needs in the service layer instead of letting the view trigger lazy queries. This rule checks `.properties`, `.yml` and `.yaml` settings files.

## database-without-ssl

Turning SSL off in the database URL sends queries and results over the network without encryption, so anyone who can observe that traffic can read it.

**Before**

```properties
spring.datasource.url=jdbc:postgresql://db.example.com:5432/app?sslmode=disable
```

**After**

```properties
spring.datasource.url=jdbc:postgresql://db.example.com:5432/app?sslmode=require
```

Remove the setting that disables SSL (such as `ssl=false`, `useSSL=false` or `sslmode=disable`), or require SSL explicitly as above. A database on `localhost` is not flagged, because that connection never leaves the machine.
The same check applies to `application.yml` and `application.yaml`.

## private-cacheable

Spring's caching works through a proxy, so `@Cacheable`, `@CachePut` and
`@CacheEvict` on a `private` method are silently ignored: the method runs
every time and nothing is cached.

**Before**

```java
@Cacheable("users")
private User findUser(long id) { ... }
```

**After**

```java
@Cacheable("users")
public User findUser(long id) { ... }
```

## swagger-in-prod

Swagger UI lists every endpoint and lets anyone try them. It is useful in development but should be off in a production profile.

**Before**

```properties
# in application-prod.properties
springdoc.swagger-ui.enabled=true
```

**After**

```properties
# in application-prod.properties
springdoc.swagger-ui.enabled=false
```

This rule only checks files named `application-prod.properties` or `application-production.properties`. Turning it on in `application.properties` is not flagged.

## optional-primitive-param

With `required = false`, a missing parameter is `null`, and `null` cannot go
into a primitive type such as `int`. The request then fails with an error
instead of using a default.

**Before**

```java
@GetMapping("/items")
public List<Item> items(@RequestParam(required = false) int page) { ... }
```

**After**

```java
public List<Item> items(@RequestParam(required = false) Integer page) { ... }
public List<Item> items(@RequestParam(defaultValue = "0") int page) { ... }
```

Use the wrapper type, or add a `defaultValue` so a missing parameter has a
value to use.

A primitive `boolean` is not reported, because Spring uses `false` when it is missing.

## health-details

`management.endpoint.health.show-details=always` shows anyone who calls `/actuator/health` your database type, disk space and the state of every service you depend on.

**Before**

```properties
management.endpoint.health.show-details=always
```

**After**

```properties
management.endpoint.health.show-details=when-authorized
```

Use `when-authorized` only if the endpoint is secured, or `never`. This rule checks `.properties`, `.yml` and `.yaml` settings files, and only flags `always`; `when-authorized` and `never` are not flagged.

## csrf-disabled

With CSRF protection off, another site can make a logged-in user's browser
send requests to your app. It is sometimes right for a pure token-based API
that does not use cookies, but it should be a choice, not a copy-paste.

**Before**

```java
http.csrf().disable();
http.csrf(csrf -> csrf.disable());
http.csrf(AbstractHttpConfigurer::disable);
```

**After**

```java
http.csrf(Customizer.withDefaults());
```

## secret-in-log

Writing a password, secret or token to a log file exposes the value to everyone who can read the logs, long after the request has finished.

**Before**

```java
log.info("Login token: {}", token);
```

**After**

```java
log.info("Login for user {}", userId);
```

Logging only the name or id of a secret, such as `secretId` or `token.getName()`, is not reported, because no secret value is written.

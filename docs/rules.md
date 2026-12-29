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

The rule skips request body types that do not require
cascading bean validation: `String`, `byte[]`, `JsonNode`,
`ObjectNode`, and types starting with `Map`.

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

## enable-web-mvc

In a Spring Boot MVC application, `@EnableWebMvc` takes full control of MVC
configuration instead of keeping Boot's MVC auto-configuration. To retain
Boot defaults while customizing MVC, use `WebMvcConfigurer` without the annotation.

These examples assume the Spring MVC and `@Configuration` imports.

**Before**

```java
@Configuration
@EnableWebMvc
public class WebConfig implements WebMvcConfigurer {
}
```

**After**

```java
@Configuration
public class WebConfig implements WebMvcConfigurer {
}
```

Keep any existing `WebMvcConfigurer` overrides and remove the unused
`EnableWebMvc` import. If full manual MVC configuration is intentional,
use the documented ignore mechanism.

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
Spring Boot 4 renamed this property to `spring.web.error.include-stacktrace`. The rule checks both names.

## error-message

Including exception messages in Spring Boot's default HTTP error responses may expose internal details. Keep those details out of client-facing responses and use restricted server logs for diagnostics.

**Before**

```properties
server.error.include-message=always
```

**After**

```properties
server.error.include-message=never
```

Spring Boot 4 renamed this property to `spring.web.error.include-message`. The rule checks both names in `application*` and `bootstrap*` files, in `.properties` and YAML format, outside test sources. See the [Spring Boot 3.5](https://docs.spring.io/spring-boot/3.5/appendix/application-properties/index.html) and [4.0](https://docs.spring.io/spring-boot/4.0/appendix/application-properties/index.html) property references.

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

Spring adds transactions through a proxy around the bean. A call from inside the same class goes straight to the method, so the proxy never sees it and no transaction starts. A call from inside another `@Transactional` method is not reported, because it already runs in that method's transaction (a class-level `@Transactional` counts for public methods), unless the called method asks for `REQUIRES_NEW`, `NESTED` or `NOT_SUPPORTED`, which the caller's transaction cannot provide.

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

## unlimited-upload

Removing multipart size limits can increase memory and disk pressure. Choose finite limits for each uploaded file and for the whole multipart request.

**Before**

```properties
spring.servlet.multipart.max-file-size=-1
spring.servlet.multipart.max-request-size=-1
```

**After**

```properties
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=12MB
```

These are example limits; choose values appropriate for your workload, including other files and multipart overhead in the request limit. The rule checks the two literal `-1` settings in `application*.properties`, `application*.yml` and `application*.yaml` files outside test sources, including the nested `spring.servlet.multipart` YAML form and the one-line YAML form.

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

## headers-disabled

Turns off Spring Security's default security
headers, removing protections such as
`X-Frame-Options` (clickjacking) and
`X-Content-Type-Options`.

**Before**

```java
http.headers().disable();
```

```java
http.headers(headers -> headers.disable());
```

**After**

```java
http.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));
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

## optional-field

`Optional` is made to be returned from a method. As a field it is not
`Serializable` and adds an extra object. As a parameter it forces every caller
to wrap the value.

**Before**

```java
private Optional<String> nickname;

public void update(Optional<String> nickname) { ... }
```

**After**

```java
private String nickname;

public Optional<String> getNickname() { return Optional.ofNullable(nickname); }
public void update(String nickname) { ... }
```

Use a plain nullable field and an overloaded method. An `Optional` return type
and an `Optional` local variable are not reported.

## final-transactional

Spring's transaction proxy (CGLIB) cannot override a `final` method, so `@Transactional` on it is ignored and the method runs without a transaction.

**Before**

```java
@Transactional
public final void transfer(Account from, Account to) { ... }
```

**After**

```java
@Transactional
public void transfer(Account from, Account to) { ... }
```

## secret-in-log

A password, secret or token passed to a log call ends up in log files, which more people can read than the code. Leave the value out.

Names that only identify or count a secret are not reported: a name ending in `Id`, `Ids`, `Name`, `Type`, `Count` or `Counter`, or a variable followed by `.getName()` or `.getId()`. A line that also logs the value, such as `token.getValue()`, is still reported.

**Before**

```java
log.info("Access token: {}", request.getAccessToken());
```

**After**

```java
log.info("Access token received for client {}", clientId);
```

## readonly-write

A read-only transaction may prevent Hibernate from flushing
changes to the database.

**Before**

```java
@Transactional(readOnly = true)
public void saveOrder(Order order) {
    repository.save(order);
}
```

**After**

```java
@Transactional
public void saveOrder(Order order) {
    repository.save(order);
}
```

This rule detects methods whose names start with `save`, `update`,
`delete`, `create`, `insert` or `remove` when annotated with
`@Transactional(readOnly = true)`.

The rule checks method names, not the actual database operations
inside the method.

## weak-bcrypt

A BCrypt strength below 10 makes stolen password hashes faster to guess.

Before:

```java
new BCryptPasswordEncoder(4);
```

After:

```java
new BCryptPasswordEncoder();
```

Use the default constructor (strength 10) or pass a strength of 10 or higher. `-1` also means "use the default" and is not reported.
## catch-throwable

Catching `Throwable` also catches serious JVM errors such as
`OutOfMemoryError` and `StackOverflowError`. Catch the specific exception
you expect and can handle instead.

**Before**

```java
int parseCount(String value) {
    try {
        return Integer.parseInt(value);
    } catch (Throwable e) {
        throw new IllegalArgumentException("Invalid count", e);
    }
}
```

**After**

```java
int parseCount(String value) {
    try {
        return Integer.parseInt(value);
    } catch (NumberFormatException e) {
        throw new IllegalArgumentException("Invalid count", e);
    }
}
```

## eager-collection

Explicitly fetching a collection eagerly loads it whenever the entity is
loaded, even when the caller does not need it. Prefer lazy collections
and fetch them explicitly for the use cases that need them.

These examples assume Jakarta Persistence and `java.util.List` /
`java.util.ArrayList` imports, plus an existing `OrderLine` entity.

**Before**

```java
@OneToMany(fetch = FetchType.EAGER)
private List<OrderLine> lines = new ArrayList<>();
```

**After**

```java
@OneToMany(fetch = FetchType.LAZY)
private List<OrderLine> lines = new ArrayList<>();
```

For a use case that needs the lines, fetch them deliberately with a fetch
join or entity graph within the appropriate transaction.

## data-on-entity

Lombok's `@Data` generates `equals`, `hashCode` and `toString` from
entity fields; including associations can load lazy collections or recurse
through bidirectional relationships. Use the narrower `@Getter` and
`@Setter` annotations instead.

These examples assume Jakarta Persistence, Lombok and the same
collection imports, plus an existing `OrderLine` entity.

**Before**

```java
@Entity
@Data
public class CustomerOrder {
    @Id
    private Long id;
    @OneToMany
    private List<OrderLine> lines = new ArrayList<>();
}
```

**After**

```java
@Entity
@Getter
@Setter
public class CustomerOrder {
    @Id
    private Long id;
    @OneToMany
    private List<OrderLine> lines = new ArrayList<>();
}
```

Choose any custom equality or string representation deliberately for the
entity's identity and lifecycle; avoid traversing lazy associations.

## bean-overriding

When two beans have the same name, enabling bean definition overriding
lets one definition silently replace the other. This can hide a configuration
mistake. Remove the duplicate definition or give the beans distinct names.

**Before**

```properties
spring.main.allow-bean-definition-overriding=true
```

**After**

```properties
spring.main.allow-bean-definition-overriding=false
```

You can also remove the setting because Spring Boot disables overriding
by default. The rule checks single-line settings in `application*.properties`
and `bootstrap*.properties` outside `src/test/`.

## debug-logging

Setting the root logger to `DEBUG` or `TRACE` increases logging verbosity
for packages that inherit it, potentially exposing request contents or tokens.
Use `INFO` as the root level and enable more detail only for the package you
are debugging.

**Before**

```properties
logging.level.root=DEBUG
```

**After**

```properties
logging.level.root=INFO
```

This rule checks root logging in `application*.properties` and
`bootstrap*.properties` files, not package-specific log levels or YAML.

## show-sql

`spring.jpa.show-sql=true` prints SQL statements to the console, adding
noise to application logs. Keep it disabled outside debugging.

**Before**

```properties
spring.jpa.show-sql=true
```

**After**

```properties
spring.jpa.show-sql=false
```

The rule checks both `.properties` and `.yml` or `.yaml` settings, including
profile-specific application files.

## static-date-format

`SimpleDateFormat` is not thread-safe. A static one is shared by every request, which can produce wrong dates under load.

**Before**

```java
private static final SimpleDateFormat FORMAT = new SimpleDateFormat("yyyy-MM-dd");
```

**After**

```java
private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
```

`DateTimeFormatter` is immutable and thread-safe. Format `java.time` types such as `LocalDate` with it.

## static-value

Spring does not inject `@Value` into a static field, so it stays `null`, `0` or `false`.

**Before**

```java
@Value("${app.name}")
private static String appName;
```

**After**

```java
private final String appName;

AppInfo(@Value("${app.name}") String appName) {
    this.appName = appName;
}
```

Use a non-static field in a Spring bean, set through its constructor.

## autowired-static

Spring does not inject `@Autowired` into a static field, so the field stays `null`.

**Before**

```java
@Autowired
private static UserRepository repository;
```

**After**

```java
private final UserRepository repository;

UserService(UserRepository repository) {
    this.repository = repository;
}
```

Remove `static` and pass the dependency to the constructor. Static methods that used the field need to become instance methods.

## thread-sleep

`Thread.sleep` blocks the current thread, so it cannot do other work while it waits. Under load, blocked threads can slow down the whole application.

**Before**

```java
public void pollStatus() throws InterruptedException {
    while (true) {
        statusService.check();
        Thread.sleep(5000);
    }
}
```

**After**

```java
@Scheduled(fixedDelay = 5000)
public void pollStatus() {
    statusService.check();
}
```

Put the method in a Spring bean and enable scheduling with `@EnableScheduling`.

## object-mapper-in-method

Creating an `ObjectMapper` on every call wastes work and ignores the settings of the one Spring Boot configures.

**Before**

```java
public String toJson(User user) throws Exception {
    ObjectMapper mapper = new ObjectMapper();
    return mapper.writeValueAsString(user);
}
```

**After**

```java
private final ObjectMapper mapper;

UserExporter(ObjectMapper mapper) {
    this.mapper = mapper;
}

public String toJson(User user) throws Exception {
    return mapper.writeValueAsString(user);
}
```

## system-exit

`System.exit` stops the whole JVM, so one failed operation takes down the application for everyone.

**Before**

```java
if (config == null) {
    System.exit(1);
}
```

**After**

```java
if (config == null) {
    throw new IllegalStateException("Configuration is missing");
}
```

Throw an exception and let the caller or Spring handle it. To shut the application down on purpose, use `SpringApplication.exit(context)`.

## tls-checks-off

Some code turns off TLS certificate checks to get past an error with a self-signed certificate. After that, anyone on the network can pretend to be the other server.

**Before**

```java
SslContextBuilder.forClient().trustManager(InsecureTrustManagerFactory.INSTANCE);
builder.setSSLHostnameVerifier(NoopHostnameVerifier.INSTANCE);
```

**After**

Trust the real certificate instead: add the server's certificate (or its CA) to the trust store, and keep the default hostname verifier.

## insecure-random

`java.util.Random` is predictable, so a token, OTP or password made with it can be guessed. `java.security.SecureRandom` should be used instead.

**Before**

```java
String otp = String.valueOf(new Random().nextInt(999999));
```

**After**

```java
String otp = String.valueOf(new SecureRandom().nextInt(999999));
```

## insecure-session-cookie

With `server.servlet.session.cookie.secure=false`, the browser sends the session cookie over plain `http://` too, where it can be read on the network.

**Before**

```properties
server.servlet.session.cookie.secure=false
```

**After**

```properties
server.servlet.session.cookie.secure=true
```

The rule checks `.properties` settings files (`application*.properties` and `bootstrap*.properties`), not YAML.

## cookie-http-only-off

`server.servlet.session.cookie.http-only=false` lets JavaScript on the page read the session cookie. If the page has an XSS bug, an attacker can then steal the session.

**Before**

```properties
server.servlet.session.cookie.http-only=false
```

**After**

```properties
server.servlet.session.cookie.http-only=true
```

Removing the setting also works, because `true` is the default.

## plain-http-url

`http://` URLs to external hosts send requests and responses without encryption, which can expose sensitive information to interception. Use `https://` instead.

Only a string that starts with the URL is reported. Names of XML features, namespaces and schemas, and the `example` of an API docs annotation, are not, because nothing is requested from them.

**Before**

```java
private static final String URL = "http://api.partner.io/v1";

restTemplate.getForObject("http://payments.example.com/api", String.class);
```

**After**

```java
private static final String URL = "https://api.partner.io/v1";

restTemplate.getForObject("https://payments.example.com/api", String.class);
```

## plain-text-passwords

`NoOpPasswordEncoder` stores passwords in plain text, so anyone who reads the database learns every password. Hash passwords with `BCryptPasswordEncoder` instead.

**Before**

```java
@Bean
PasswordEncoder passwordEncoder() {
    return NoOpPasswordEncoder.getInstance();
}
```

**After**

```java
@Bean
PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```

## permit-all-paths

`permitAll()` on `/**` lets everyone reach every endpoint without logging in. Require authentication, or narrow the pattern to the paths that are public.

**Before**

```java
http.authorizeHttpRequests(auth -> auth
        .requestMatchers("/**").permitAll());
```

**After**

```java
http.authorizeHttpRequests(auth -> auth
        .requestMatchers("/login", "/public/**").permitAll()
        .anyRequest().authenticated());
```

## open-actuator

Exposing every Actuator web endpoint can reveal internal application information. List only the endpoints you need, such as `health,info`.

**Before**

```properties
management.endpoints.web.exposure.include=*
```

**After**

```properties
management.endpoints.web.exposure.include=health,info
```

## weak-hash

MD5 and SHA-1 are broken hash algorithms, so a hash made with them can be reversed or forged. Use SHA-256 or stronger, or BCrypt/Argon2 for passwords.

**Before**

```java
MessageDigest digest = MessageDigest.getInstance("MD5");
```

**After**

```java
MessageDigest digest = MessageDigest.getInstance("SHA-256");
```

## circular-references

Setting `spring.main.allow-circular-references=true` lets beans that depend on each other start anyway, which hides a design problem instead of fixing it. Remove the property and break the cycle: move the shared logic into a third bean that both can use, so the dependency only points one way.

**Before**

```java
@Service
class OrderService {
    OrderService(PaymentService payments) { }
}

@Service
class PaymentService {
    PaymentService(OrderService orders) { }
}
```

**After**

```java
@Service
class OrderService {
    OrderService(PaymentService payments) { }
}

@Service
class PaymentService {
    PaymentService(OrderLookup orders) { }
}

@Service
class OrderLookup {
    // Shared read logic both services can depend on.
}
```

If you cannot restructure yet, injecting one side with `@Lazy` is a smaller stopgap than allowing cycles everywhere.

## profile-in-profile-file

A profile-specific file such as `application-dev.properties` is only loaded when that profile is already active, so setting `spring.profiles.active` inside it is invalid and can prevent Spring Boot from starting. Remove the line and activate the profile from outside the file.

**Before**

```properties
# application-dev.properties
spring.profiles.active=dev
```

**After**

```bash
java -jar app.jar --spring.profiles.active=dev
```

You can also set the `SPRING_PROFILES_ACTIVE` environment variable, or put `spring.profiles.active=dev` in the main `application.properties`.

## cacheable-void

`@Cacheable` stores the return value of a method. A `void` method returns nothing, so there is nothing to cache and the annotation does nothing. Return the value you want cached.

**Before**

```java
@Cacheable("prices")
public void loadPrice(Long id) {
    // Fetches the price but returns nothing to cache.
}
```

**After**

```java
@Cacheable("prices")
public BigDecimal loadPrice(Long id) {
    return priceRepository.findPriceById(id);
}
```

If the method changes data instead, `@CacheEvict` or `@CachePut` is usually the annotation you want.

## format-in-log

`String.format` builds the whole message even when that log level is turned off. Use SLF4J `{}` placeholders instead, so the message is only built when it will actually be logged.

**Before**

```java
log.debug(String.format("User %s loaded %d orders", userId, count));
```

**After**

```java
log.debug("User {} loaded {} orders", userId, count);
```

String concatenation in a log call, such as `"User " + userId`, has the same problem.

## cached-thread-pool

`Executors.newCachedThreadPool()` creates a new thread whenever all existing threads are busy, with no upper limit. Under load that can create thousands of threads and run the JVM out of memory. Use a bounded pool instead.

**Before**

```java
ExecutorService executor = Executors.newCachedThreadPool();
```

**After**

```java
ExecutorService executor = new ThreadPoolExecutor(
        10, 20, 60L, TimeUnit.SECONDS,
        new LinkedBlockingQueue<>(100));
```

Pick the pool and queue sizes for your workload, and decide what should happen when the queue is full instead of letting threads grow without limit.

## query-without-modifying

A `@Query` that updates or deletes data needs `@Modifying`, otherwise Spring Data treats it as a read query and it fails at runtime. Add `@Modifying`, and run it inside a transaction.

**Before**

```java
@Query("UPDATE User u SET u.active = false WHERE u.id = :id")
void deactivate(@Param("id") Long id);
```

**After**

```java
@Modifying
@Transactional
@Query("UPDATE User u SET u.active = false WHERE u.id = :id")
int deactivate(@Param("id") Long id);
```

Returning `int` tells you how many rows were changed. Add `clearAutomatically = true` to `@Modifying` if already-loaded entities in the persistence context would otherwise be stale.

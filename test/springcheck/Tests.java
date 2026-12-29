package springcheck;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Tests {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws IOException {
        hardcodedSecret();
        fieldInjection();
        privateTransactional();
        finalTransactional();
        privateAsync();
        missingValid();
        requestMappingAnyMethod();
        systemOut();       
        databaseWithoutSsl();
        swaggerInProd();
        profileInProfileFile();
        skipsBuildFolders();
        changedSince();
        inlineIgnore();
        fileIgnore();
        projectConfig();
        output();
        jsonOutput();
        sarifOutput();
        arguments();
        version();
        countByRule();
        emptyCatch();
        catchThrowable();
        openRequests();
        plainTextPasswords();
        listRules();
        readmeListsEveryRule();
        longStrings();
        errorStacktrace();
        printStackTrace();
        exceptionWithoutCause();
        sqlConcatenation();
        transactionalSelfCall();
        h2Console();
        actuatorShowValues();
        eagerCollection();
        openCors();
        objectMapperInMethod();
        openInView();
        circularReferences();
        beanOverriding();
        debugLogging();
        dataOnEntity();
        showSql();
        staticDateFormat();
        threadSleep();
        cachedThreadPool();
        permitAllPaths();
        openActuator();
        systemExit();
        privateCacheable();
        cacheableVoid();
        weakHash();
        insecureRandom();
        tlsChecksOff();
        insecureSessionCookie();
        errorMessage();
        staticValue();
        unlimitedUpload();
        secretInLog();
        autowiredStatic();
        headersDisabled();
        missingFolder();
        optionalPrimitiveParam();
        healthDetails();
        cookieHttpOnlyOff();
        csrfDisabled();
        queryWithoutModifying();
        optionalField();
        readOnlyWrite();
        weakBcrypt();
        enableWebMvc();
        formatInLog();
        plainHttpUrl();
        postConstructTransactional();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void hardcodedSecret() {
        Rule rule = new HardcodedSecretRule();
        String file = "src/main/resources/application.properties";
        finds("plain password", rule, file, "spring.datasource.password=abc123", 1);
        finds("secret as default value", rule, file, "app.api-key=${API_KEY:abc123}", 1);
        finds("quoted yaml secret", rule, "application.yml", "jwt:\n  secret: \"abc123\"", 2);
        findsNothing("environment variable", rule, file, "spring.datasource.password=${DB_PASSWORD}");
        findsNothing("empty default value", rule, file, "app.api-key=${API_KEY:}");
        findsNothing("empty value", rule, file, "spring.datasource.password=");
        findsNothing("commented line", rule, file, "#app.secret=abc123");
        findsNothing("other setting", rule, file, "app.jwt.expiration-ms=86400000");
        same("skips test settings", false, rule.checks("src/test/resources/application.properties"));
    }

    private static void errorStacktrace() {
        Rule rule = new ErrorStacktraceRule();
        String file = "src/main/resources/application.properties";
        finds("always in properties", rule, file, "server.port=8080\nserver.error.include-stacktrace=always", 2);
        finds("always in nested yaml", rule, "application.yml", "server:\n  error:\n    include-stacktrace: always", 3);
        finds("always on one yaml line", rule, "application-prod.yaml", "server.error.include-stacktrace: \"always\" # todo", 1);
        findsNothing("never", rule, file, "server.error.include-stacktrace=never");
        findsNothing("on param", rule, file, "server.error.include-stacktrace=on_param");
        findsNothing("never in yaml", rule, "application.yml", "    include-stacktrace: never");
        findsNothing("commented stacktrace", rule, file, "#server.error.include-stacktrace=always");
        findsNothing("other error setting", rule, file, "server.error.include-message=always");
        same("checks yaml", true, rule.checks("src/main/resources/application.yaml"));
        same("skips test stacktrace settings", false, rule.checks("src/test/resources/application.yml"));
        same("skips java", false, rule.checks("src/main/java/Application.java"));
        finds("spring boot 4 name", rule, file, "spring.web.error.include-stacktrace=always", 1);
        findsNothing("spring boot 4 name never", rule, file, "spring.web.error.include-stacktrace=never");
        finds("spring boot 4 name on one yaml line", rule, "application.yml", "spring.web.error.include-stacktrace: always", 1);
    }

    private static void plainTextPasswords() {
        Rule rule = new PlainTextPasswordsRule();
        String file = "src/main/java/com/example/SecurityConfig.java";
        finds("getInstance", rule, file, "return NoOpPasswordEncoder.getInstance();", 1);
        finds("new instance", rule, file, "PasswordEncoder encoder = new NoOpPasswordEncoder();", 1);
        findsNothing("bcrypt", rule, file, "return new BCryptPasswordEncoder();");
        findsNothing("comment", rule, file, "// NoOpPasswordEncoder is only for tests");
        findsNothing("import", rule, file, "import org.springframework.security.crypto.password.NoOpPasswordEncoder;");
        findsNothing("string", rule, file, "String example = \"NoOpPasswordEncoder\";");
        same("skips test code", false, rule.checks("src/test/java/com/example/SecurityConfigTest.java"));
    }


    private static void showSql() {
        Rule rule = new ShowSqlRule();
        String file = "src/main/resources/application.properties";
        finds("show-sql enabled in properties", rule, file, "server.port=8080\nspring.jpa.show-sql=true", 2);
        finds("show-sql enabled with spaces", rule, file, "spring.jpa.show-sql = TRUE", 1);
        finds("show-sql enabled in nested yaml", rule, "application.yml",
                "spring:\n  jpa:\n    show-sql: true", 3);
        finds("show-sql on one yaml line", rule, "application-prod.yaml",
                "spring.jpa.show-sql: \"true\" # debug", 1);
        finds("show-sql short yaml key", rule, "application.yml", "show-sql: true", 1);
        findsNothing("show-sql disabled in properties", rule, file, "spring.jpa.show-sql=false");
        findsNothing("show-sql disabled in yaml", rule, "application.yml", "show-sql: false");
        findsNothing("commented show-sql", rule, file, "#spring.jpa.show-sql=true");
        findsNothing("commented yaml show-sql", rule, "application.yml", "# show-sql: true");
        findsNothing("unrelated setting", rule, file, "app.show-sql=true");
        findsNothing("not a boolean true", rule, file, "spring.jpa.show-sql=truex");
        findsNothing("unrelated true value", rule, "application.yml", "show-sql: truex");
        same("checks profile properties", true, rule.checks("src/main/resources/application-prod.properties"));
        same("checks bootstrap yaml", true, rule.checks("bootstrap.yaml"));
        same("skips test show-sql settings", false, rule.checks("src/test/resources/application.yml"));
        same("skips unrelated configuration", false, rule.checks("other.properties"));
        same("skips java files", false, rule.checks("src/main/java/Application.java"));
    }

    private static void fieldInjection() {
        Rule rule = new FieldInjectionRule();
        String file = "src/main/java/UserController.java";
        finds("field on next line", rule, file, "class A {\n    @Autowired\n    private UserService service;\n}", 2);
        finds("field on same line", rule, file, "@Autowired private UserService service;", 1);
        finds("field with qualifier", rule, file, "@Autowired\n@Qualifier(\"main\")\nprivate Map<String, User> users;", 1);
        findsNothing("constructor", rule, file, "@Autowired\npublic UserController(UserService service) {");
        findsNothing("setter", rule, file, "@Autowired\npublic void setService(UserService service) {");
        findsNothing("no annotation", rule, file, "private final UserService service;");
    }

    private static void privateTransactional() {
        Rule rule = new PrivateTransactionalRule();
        String file = "src/main/java/OrderService.java";
        finds("private method on next line", rule, file, "class A {\n    @Transactional\n    private void save() {\n    }\n}", 2);
        finds("private method on same line", rule, file, "@Transactional private void save() {", 1);
        finds("private method with options", rule, file, "@Transactional(readOnly = true)\nprivate List<String> findAll() {", 1);
        findsNothing("public method", rule, file, "@Transactional\npublic void save() {");
        findsNothing("protected method", rule, file, "@Transactional\nprotected void save() {");
        findsNothing("different annotation", rule, file, "@TransactionalEventListener\nprivate void onOrder() {");
    }

    private static void finalTransactional() {
        Rule rule = new FinalTransactionalRule();
        String file = "src/main/java/AccountService.java";
        finds("final method on next line", rule, file, "@Transactional\npublic final void transfer(Account from, Account to) {", 1);
        finds("final method on same line", rule, file, "@Transactional public final void transfer(Account from, Account to) {", 1);
        finds("final method with options", rule, file, "@Transactional(readOnly = true)\nprotected final List<String> findAll() {", 1);
        findsNothing("method that is not final", rule, file, "@Transactional\npublic void transfer(Account from, Account to) {");
        findsNothing("final method without annotation", rule, file, "public final void helper() {");
        findsNothing("final parameter", rule, file, "@Transactional\npublic void save(final Account account) {");
        findsNothing("private final method", rule, file, "@Transactional\nprivate final void save() {");
    }

    private static void privateAsync() {
        Rule rule = new PrivateAsyncRule();
        String file = "src/main/java/EmailService.java";
        finds("private method on next line", rule, file, "class A {\n    @Async\n    private void sendEmail(String to) {\n    }\n}", 2);
        finds("private method on same line", rule, file, "@Async private CompletableFuture<Void> refresh() {", 1);
        finds("private method with executor", rule, file, "@Async(\"mailExecutor\")\nprivate void sendEmail(String to) {", 1);
        findsNothing("public method", rule, file, "@Async\npublic void sendEmail(String to) {");
        findsNothing("no annotation", rule, file, "private void helper() {");
    }

    private static void missingValid() {
        Rule rule = new MissingValidRule();
        String file = "src/main/java/UserController.java";
        finds("request body without valid", rule, file, "public User save(@RequestBody User user) {", 1);
        finds("valid only on another parameter", rule, file, "public User update(@Valid @PathVariable Long id, @RequestBody User user) {", 1);
        finds("request body with options and no valid", rule, file, "public User save(@RequestBody(required = false) User user) {", 1);
        findsNothing("valid before request body", rule, file, "public User save(@Valid @RequestBody User user) {");
        findsNothing("valid after request body", rule, file, "public User save(@RequestBody @Valid User user) {");
        findsNothing("valid after request body with options", rule, file, "public User save(@RequestBody(required = false) @Valid User user) {");
        findsNothing("validated before request body", rule, file, "public User save(@Validated @RequestBody User user) {");
        findsNothing("valid on previous line", rule, file, "public User save(\n    @Valid\n    @RequestBody User user) {");
        findsNothing("commented line", rule, file, "// public User save(@RequestBody User user) {");
        // Request body types that don't need cascading validation
        finds("DTO without valid", rule, file, "public User create(@RequestBody UserRequest request) {", 1);
        findsNothing("String request body", rule, file, "public String exchange(@RequestBody String query) {");
        findsNothing("byte array request body", rule, file, "public void upload(@RequestBody byte[] data) {");
        findsNothing("JsonNode request body", rule, file, "public void patch(@RequestBody JsonNode patch) {");
        findsNothing("ObjectNode request body", rule, file, "public void patch(@RequestBody ObjectNode patch) {");
        findsNothing("Map request body", rule, file, "public void raw(@RequestBody Map<String, Object> body) {");
        // Annotation between @RequestBody and parameter type
        findsNothing("String request body with NotNull", rule, file, "public String exchange(@RequestBody @NotNull String query) {");
        findsNothing("fully qualified String request body", rule, file, "public String exchange(@RequestBody java.lang.String query) {");
        findsNothing("fully qualified JsonNode request body", rule, file, "public void patch(@RequestBody com.fasterxml.jackson.databind.JsonNode patch) {");
        findsNothing("fully qualified Map request body", rule, file, "public void raw(@RequestBody java.util.Map<String, Object> body) {");
    }

    private static void requestMappingAnyMethod() {
        Rule rule = new RequestMappingAnyMethodRule();
        String file = "src/main/java/UserController.java";
        finds("path only", rule, file, "@RequestMapping(\"/users\")\npublic List<User> users() {", 1);
        finds("named path", rule, file, "@RequestMapping(value = \"/users\")", 1);
        finds("no options", rule, file, "@RequestMapping\npublic List<User> users() {", 1);
        finds("method on same line", rule, file, "@RequestMapping(\"/users\") public List<User> users() {", 1);
        finds("another annotation follows", rule, file,
                "@RequestMapping(\"/users\")\n@PreAuthorize(\"hasRole('ADMIN')\")\npublic List<User> users() {", 1);
        finds("options on several lines", rule, file,
                "@RequestMapping(\n    value = \"/users\",\n    produces = \"text/plain\")\npublic String users() {", 1);
        finds("method only in the path", rule, file, "@RequestMapping(\"/users?method=x\")\npublic String users() {", 1);
        finds("method in a class with a prefix", rule, file,
                "@RequestMapping(\"/api\")\nclass A {\n    @RequestMapping(\"/users\")\n    String users() {", 3);
        findsNothing("with a method", rule, file,
                "@RequestMapping(value = \"/users\", method = RequestMethod.GET)\npublic List<User> users() {");
        findsNothing("method on a later line", rule, file,
                "@RequestMapping(\n    value = \"/users\",\n    method = RequestMethod.GET)\npublic List<User> users() {");
        findsNothing("method after a list of paths", rule, file,
                "@RequestMapping(value = {\n    \"/a\", \"/b\" },\n    method = RequestMethod.GET)\npublic String users() {");
        findsNothing("class after a list in another annotation", rule, file,
                "@RequestMapping(\"/api\")\n@Import({\n    A.class })\npublic class UserController {");
        findsNothing("specific mapping", rule, file, "@GetMapping(\"/users\")\npublic List<User> users() {");
        findsNothing("class", rule, file, "@RequestMapping(\"/api\")\npublic class UserController {");
        findsNothing("class after another annotation", rule, file,
                "@RequestMapping(\"/api\")\n@CrossOrigin(origins = \"https://example.com\")\npublic final class UserController {");
        findsNothing("interface", rule, file, "@RequestMapping(\"/api\")\ninterface UserApi {");
        findsNothing("commented line", rule, file, "// @RequestMapping(\"/users\")\npublic List<User> users() {");
    }

    private static void printStackTrace() {
        Rule rule = new PrintStackTraceRule();
        String file = "src/main/java/UserService.java";
        finds("printStackTrace call", rule, file, "try {\n    save();\n} catch (Exception e) {\n    e.printStackTrace();\n}", 4);
        finds("printStackTrace with stream", rule, file, "ex.printStackTrace(System.err);", 1);
        finds("printStackTrace with space before paren", rule, file, "e.printStackTrace ();", 1);
        finds("printStackTrace after string", rule, file, "String a = \"x // y\"; e.printStackTrace();", 1);
        finds("printStackTrace after quote char", rule, file, "if (c == '\"') e.printStackTrace();", 1);
        findsNothing("logger call", rule, file, "log.error(\"Could not save user\", e);");
        findsNothing("single-line comment", rule, file, "// e.printStackTrace();");
        findsNothing("comment after code", rule, file, "log.error(\"err\", e); // e.printStackTrace();");
        findsNothing("block comment", rule, file, "/*\n * e.printStackTrace();\n */");
        findsNothing("text in string", rule, file, "String msg = \"e.printStackTrace();\";");
        findsNothing("method name without dot", rule, file, "private void printStackTrace() {}");
        same("skips test java files", false, rule.checks("src/test/java/UserServiceTest.java"));
        same("skips properties files", false, rule.checks("src/main/resources/application.properties"));
    }

    private static void exceptionWithoutCause() {
        Rule rule = new ExceptionWithoutCauseRule();
        String file = "src/main/java/OrderService.java";
        finds("message without cause", rule, file,
                "} catch (IOException e) {\n    throw new IllegalStateException(e.getMessage());\n}", 2);
        finds("qualified type and spaces", rule, file,
                "throw new java.lang.RuntimeException( ex.getMessage() );", 1);
        findsNothing("message and cause", rule, file, "throw new IllegalStateException(e.getMessage(), e);");
        findsNothing("context and cause", rule, file, "throw new IllegalStateException(\"Could not read the file\", e);");
        findsNothing("cause alone", rule, file, "throw new RuntimeException(e);");
        findsNothing("comment", rule, file, "// throw new RuntimeException(e.getMessage());");
        findsNothing("string", rule, file, "String example = \"throw new RuntimeException(e.getMessage());\";");
        same("skips tests", false, rule.checks("src/test/java/OrderServiceTest.java"));
        same("skips other file types", false, rule.checks("src/main/resources/application.properties"));
    }

    private static void sqlConcatenation() {
        Rule rule = new SqlConcatenationRule();
        String file = "src/main/java/UserRepository.java";
        finds("query with a name added", rule, file,
                "jdbcTemplate.queryForList(\"select * from users where name = '\" + name + \"'\");", 1);
        finds("createQuery with an email added", rule, file,
                "entityManager.createQuery(\"select u from User u where u.email = '\" + email + \"'\");", 1);
        finds("createNativeQuery with an id added", rule, file,
                "entityManager.createNativeQuery(\"delete from orders where id = \" + id);", 1);
        finds("update with an id added", rule, file, "jdbcTemplate.update(\"delete from users where id = \" + id);", 1);
        finds("execute with a role added", rule, file, "statement.execute(\"update users set role = '\" + role + \"'\");", 1);
        finds("queryForObject with a value added", rule, file,
                "int count = jdbc.queryForObject(\"select count(*) from users where name = '\" + name + \"'\", Integer.class);", 1);
        finds("literal before the value", rule, file, "jdbc.query(\"select * from users \" + \"where name = '\" + name + \"'\");", 1);
        finds("constant added", rule, file, "jdbc.query(\"select * from \" + TABLE_NAME);", 1);
        finds("number and value added", rule, file, "jdbc.query(\"select * from users limit \" + 10 + offset);", 1);
        finds("plus sign inside the sql", rule, file, "jdbc.query(\"select '+' from users where id = \" + id);", 1);
        finds("escaped quote before the value", rule, file,
                "jdbc.query(\"select \\\"name\\\" from users where id = \" + id);", 1);
        finds("backslash before the closing quote", rule, file, "jdbc.query(\"select a\\\\\" + id);", 1);
        finds("quote character before the call", rule, file, "if (c == '\"') jdbc.query(\"select \" + x);", 1);
        finds("upper case sql", rule, file, "jdbc.query(\"SELECT * FROM users WHERE id = \" + id);", 1);
        finds("call after a block comment", rule, file, "/* first */ jdbc.query(\"select \" + x);", 1);
        finds("call after a text block ends", rule, file,
                "String a = \"\"\"\n    text\n    \"\"\"; jdbc.query(\"select \" + x);", 3);
        findsNothing("two literals", rule, file, "jdbc.query(\"select * from users \" + \"order by name\");");
        findsNothing("two literals in a variable", rule, file, "String sql = \"select * from users \" + \"order by name\";");
        findsNothing("parameter", rule, file, "jdbcTemplate.queryForList(\"select * from users where name = ?\", name);");
        findsNothing("named parameter", rule, file, "entityManager.createQuery(\"select u from User u where u.email = :email\");");
        findsNothing("value in a later argument", rule, file, "jdbc.queryForList(\"select * from users where id = ?\", \"a\" + id);");
        findsNothing("number added to a literal", rule, file, "jdbc.query(\"select * from users limit \" + 10);");
        findsNothing("plus sign only inside the sql", rule, file, "jdbc.query(\"select a + b from users\");");
        findsNothing("escaped quote and plus sign", rule, file, "jdbc.query(\"select \\\"a + b\\\" from users\");");
        findsNothing("digest update", rule, file, "digest.update(\"a\" + x);");
        findsNothing("execute with text that is not sql", rule, file, "executor.execute(\"job \" + id);");
        findsNothing("query string parameter", rule, file, "builder.query(\"name=\" + name);");
        findsNothing("query string parameter named like sql", rule, file, "builder.query(\"from=\" + from);");
        findsNothing("call in a line comment", rule, file, "// jdbc.query(\"select \" + x);");
        findsNothing("call after code in a comment", rule, file, "log.info(x); // jdbc.query(\"select \" + x);");
        findsNothing("call in a block comment", rule, file, "/*\njdbc.query(\"select \" + x);\n*/");
        findsNothing("call in a string", rule, file, "String s = \"jdbc.query(\\\"select \\\" + x)\";");
        findsNothing("call in a text block", rule, file, "String sql = \"\"\"\n    jdbc.query(\"select \" + x);\n    \"\"\";");
        same("skips test code", false, rule.checks("src/test/java/UserRepositoryTest.java"));
    }

    private static void transactionalSelfCall() {
        Rule rule = new TransactionalSelfCallRule();
        String file = "src/main/java/OrderService.java";
        String saveOne = "@Transactional\npublic void saveOne(Row row) {\n}";
        // The issue's example: a @Transactional method called from another method of the same class.
        finds("issue example", rule, file, "public void importAll(List<Row> rows) {\n    for (Row row : rows) {\n        saveOne(row);\n    }\n}\n\n" + saveOne, 3);
        findsNothing("issue example: another bean", rule, file, "public void importAll(Row row) {\n    orderService.saveOne(row);\n}\n" + saveOne);
        findsNothing("issue example: method without @Transactional", rule, file, "public void run() {\n    this.helper();\n}\npublic void helper() {\n}\n" + saveOne);
        findsNothing("declaration only", rule, file, saveOne);

        finds("this.name call", rule, file, "public void run(Row row) {\n    this.saveOne(row);\n}\n" + saveOne, 2);
        finds("call after return", rule, file, "public Row run(Row row) {\n    return saveOne(row);\n}\n" + saveOne, 2);
        finds("call after else", rule, file, "public void run(Row row) {\n    if (row == null) {\n    } else saveOne(row);\n}\n" + saveOne, 3);
        finds("call in lambda", rule, file, "public void run(List<Row> rows) {\n    rows.forEach(row -> saveOne(row));\n}\n" + saveOne, 2);
        finds("call with arguments on the next line", rule, file, "public void run(Row row) {\n    saveOne(\n        row);\n}\n" + saveOne, 2);
        finds("this on one line, name on the next", rule, file, "public void run(Row row) {\n    this\n        .saveOne(row);\n}\n" + saveOne, 3);
        finds("this. then the name on the next line", rule, file, "public void run(Row row) {\n    this.\n        saveOne(row);\n}\n" + saveOne, 3);
        // Inside another @Transactional method the call already runs in that transaction.
        findsNothing("call inside another @Transactional method", rule, file, "@Transactional\npublic void importAll(List<Row> rows) {\n    saveOne(rows.get(0));\n}\n" + saveOne);
        findsNothing("call in a lambda inside a @Transactional method", rule, file, "@Transactional\npublic void importAll(List<Row> rows) {\n    rows.forEach(row -> saveOne(row));\n}\n" + saveOne);
        findsNothing("recursive call", rule, file, "@Transactional\npublic void saveOne(Row row) {\n    if (row.isBad()) saveOne(row.fixed());\n}");
        // Propagation the caller's transaction cannot provide is still reported.
        finds("REQUIRES_NEW inside a @Transactional method", rule, file, "@Transactional\npublic void importAll(Row row) {\n    saveOne(row);\n}\n@Transactional(propagation = Propagation.REQUIRES_NEW)\npublic void saveOne(Row row) {\n}", 3);
        finds("NESTED inside a @Transactional method", rule, file, "@Transactional\npublic void importAll(Row row) {\n    saveOne(row);\n}\n@Transactional(propagation = Propagation.NESTED)\npublic void saveOne(Row row) {\n}", 3);
        finds("NOT_SUPPORTED inside a @Transactional method", rule, file, "@Transactional\npublic void importAll(Row row) {\n    saveOne(row);\n}\n@Transactional(propagation = Propagation.NOT_SUPPORTED)\npublic void saveOne(Row row) {\n}", 3);
        findsNothing("REQUIRED inside a @Transactional method", rule, file, "@Transactional\npublic void importAll(Row row) {\n    saveOne(row);\n}\n@Transactional(propagation = Propagation.REQUIRED)\npublic void saveOne(Row row) {\n}");
        finds("call after the @Transactional method ends", rule, file, "@Transactional\npublic void importAll(Row row) {\n}\npublic void run(Row row) {\n    saveOne(row);\n}\n" + saveOne, 5);
        findsNothing("class-level @Transactional covers a public caller", rule, file, "@Transactional\npublic class OrderService {\n    public void importAll(Row row) {\n        saveOne(row);\n    }\n    @Transactional\n    public void saveOne(Row row) {\n    }\n}");
        finds("class-level @Transactional does not cover a private caller", rule, file, "@Transactional\npublic class OrderService {\n    private void importAll(Row row) {\n        saveOne(row);\n    }\n    @Transactional\n    public void saveOne(Row row) {\n    }\n}", 4);
        finds("call after a char literal with a quote", rule, file, "public void run(Row row) {\n    char q = '\"';\n    saveOne(row);\n}\n" + saveOne, 3);
        same("two calls", List.of(2, 4), linesFound(rule, file, "public void run(Row row) {\n    saveOne(row);\n    other();\n    saveOne(row);\n}\n" + saveOne));

        finds("annotation with arguments", rule, file, "@Transactional(readOnly = true)\npublic List<Row> findAll() {\n    return null;\n}\npublic void run() {\n    findAll();\n}", 6);
        finds("annotation arguments over several lines", rule, file, "@Transactional(\n        readOnly = true,\n        timeout = 5)\npublic void saveOne(Row row) {\n}\npublic void run(Row row) {\n    saveOne(row);\n}", 7);
        finds("annotation on the same line as the method", rule, file, "@Transactional public void saveOne(Row row) {\n}\npublic void run(Row row) {\n    saveOne(row);\n}", 4);
        finds("other annotation between", rule, file, "@Transactional\n@Measured(\"save\")\npublic void saveOne(Row row) {\n}\npublic void run(Row row) {\n    saveOne(row);\n}", 6);
        finds("comment and blank line between", rule, file, "@Transactional\n// keeps the transaction open\n\npublic void saveOne(Row row) {\n}\npublic void run(Row row) {\n    saveOne(row);\n}", 7);
        finds("block comment between", rule, file, "@Transactional\n/* not the proxy */\npublic void saveOne(Row row) {\n}\npublic void run(Row row) {\n    saveOne(row);\n}", 6);
        finds("fully qualified annotation", rule, file, "@org.springframework.transaction.annotation.Transactional\npublic void saveOne(Row row) {\n}\npublic void run(Row row) {\n    saveOne(row);\n}", 5);
        findsNothing("TransactionalEventListener is not @Transactional", rule, file, "@TransactionalEventListener\npublic void onOrder(Row row) {\n}\npublic void run(Row row) {\n    onOrder(row);\n}");
        findsNothing("class-level @Transactional marks no method", rule, file, "@Transactional\npublic class OrderService {\n    public void run(Row row) {\n        saveOne(row);\n    }\n    public void saveOne(Row row) {\n    }\n}");
        findsNothing("class-level @Transactional and constructor", rule, file, "@Transactional\npublic class OrderService {\n    public OrderService(Row row) {\n    }\n    public void run() {\n        OrderService other = new OrderService(null);\n    }\n}");
        findsNothing("annotated constructor is not a method", rule, file, "@Transactional\npublic OrderService(Row row) {\n}\npublic void run(Row row) {\n    OrderService(row);\n}");
        findsNothing("annotated record header is not a method", rule, file, "@Transactional\npublic record OrderLine(String id) {\n}\npublic void run() {\n    OrderLine(\"x\");\n}");
        findsNothing("annotation in a comment", rule, file, "// @Transactional\npublic void saveOne(Row row) {\n}\npublic void run(Row row) {\n    saveOne(row);\n}");
        findsNothing("annotation in a string", rule, file, "String note = \"@Transactional\";\npublic void saveOne(Row row) {\n}\npublic void run(Row row) {\n    saveOne(row);\n}");

        findsNothing("super call", rule, file, "public void run(Row row) {\n    super.saveOne(row);\n}\n" + saveOne);
        findsNothing("call through a field of this", rule, file, "public void run(Row row) {\n    this.other.saveOne(row);\n}\n" + saveOne);
        findsNothing("call through Outer.this", rule, file, "public void run(Row row) {\n    Outer.this.saveOne(row);\n}\n" + saveOne);
        findsNothing("method references", rule, file, "rows.forEach(this::saveOne);\nrows.forEach(OrderService::saveOne);\n" + saveOne);
        findsNothing("new of the same name", rule, file, "public void run() {\n    Object x = new saveOne(null);\n}\n" + saveOne);
        findsNothing("longer names", rule, file, "public void run(Row row) {\n    resaveOne(row);\n    saveOneAll(row);\n}\n" + saveOne);
        findsNothing("chained on the next line", rule, file, "public void run(Row row) {\n    orderService\n        .saveOne(row);\n}\n" + saveOne);
        findsNothing("overload declared in the file", rule, file, "public void run(Row row) {\n    saveOne(row, 2);\n    saveOne(row);\n}\n" + saveOne + "\npublic void saveOne(Row row, int retries) {\n}");
        findsNothing("same name in two classes", rule, file, "@Transactional\npublic class OrderService {\n    @Transactional\n    public void save(Row row) {\n    }\n}\nclass ReportService {\n    public void save(Row row) {\n    }\n    public void run(Row row) {\n        save(row);\n    }\n}");
        findsNothing("text in a string", rule, file, "public void run(Row row) {\n    log(\"call saveOne(row) later\");\n}\n" + saveOne);
        findsNothing("escaped quote in a string", rule, file, "public void run(Row row) {\n    String s = \"say \\\"saveOne(row)\\\"\";\n}\n" + saveOne);
        findsNothing("line comment", rule, file, "public void run(Row row) {\n    // saveOne(row);\n}\n" + saveOne);
        findsNothing("block comment over lines", rule, file, "public void run(Row row) {\n    /*\n    saveOne(row);\n    */\n}\n" + saveOne);
        findsNothing("javadoc", rule, file, "/**\n * Calls saveOne(row) first.\n */\npublic void run(Row row) {\n}\n" + saveOne);
        findsNothing("text block", rule, file, "String sql = \"\"\"\n    saveOne(row);\n    \"\"\";\n" + saveOne);
        same("skips test java files", false, rule.checks("src/test/java/OrderServiceTest.java"));
        same("skips non-java files", false, rule.checks("README.md"));
        same("checks service files", true, rule.checks(file));
    }

    /** A very long string, such as an image as text, once stopped the whole check with a StackOverflowError. */
    private static void longStrings() {
        String text = "x".repeat(100_000);
        List<String> code = List.of("class Images {", "    String icon = \"" + text + "\";", "}");
        for (Rule rule : Rules.all()) {
            boolean finished = true;
            try {
                rule.run("src/main/java/Images.java", code);
                rule.run("src/main/resources/application.yml", List.of("icon: \"" + text + "\""));
            } catch (StackOverflowError error) {
                finished = false;
            }
            same("long string in " + rule.name(), true, finished);
        }
    }

    private static void optionalPrimitiveParam() {
        Rule rule = new OptionalPrimitiveParamRule();
        String file = "src/main/java/ItemController.java";
        finds("optional int", rule, file,
                "public List<Item> items(@RequestParam(required = false) int page) { return null; }", 1);
        finds("optional long with name", rule, file,
                "void run(@RequestParam(value = \"id\", required=false) long id) { }", 1);
        findsNothing("boolean, which Spring sets to false", rule, file,
                "void run(@RequestParam(required = false) boolean flag) { }");
        finds("annotation over lines", rule, file,
                "void run(@RequestParam(\n        required = false)\n        long id) { }", 1);
        finds("other annotation and final", rule, file,
                "void run(@RequestParam(required = false) @Min(0) final double score) { }", 1);
        findsNothing("wrapper type", rule, file,
                "public List<Item> items(@RequestParam(required = false) Integer page) { return null; }");
        findsNothing("default value", rule, file,
                "public List<Item> items(@RequestParam(defaultValue = \"0\") int page) { return null; }");
        findsNothing("default value and not required", rule, file,
                "void run(@RequestParam(required = false, defaultValue = \"0\") int page) { }");
        findsNothing("required primitive", rule, file,
                "void run(@RequestParam int page) { }");
        finds("fully qualified annotation", rule, file,
                "void run(@org.springframework.web.bind.annotation.RequestParam(required = false) char grade) { }", 1);
        findsNothing("primitive array", rule, file,
                "void run(@RequestParam(required = false) int[] pages) { }");
        findsNothing("c-style array", rule, file,
                "void run(@RequestParam(required = false) int pages[]) { }");
        findsNothing("varargs", rule, file,
                "void run(@RequestParam(required = false) int... pages) { }");
        findsNothing("incomplete at end of file", rule, file,
                "void run(@RequestParam(required = false) final");
        findsNothing("comment", rule, file,
                "// @RequestParam(required = false) int page");
        findsNothing("text in a string", rule, file,
                "String example = \"@RequestParam(required = false) int page\";");
        same("skips test code", false, rule.checks("src/test/java/ItemControllerTest.java"));
        same("checks controller files", true, rule.checks(file));
    }

    private static void systemOut() {
        Rule rule = new SystemOutRule();
        String file = "src/main/java/UserService.java";
        finds("println", rule, file, "int a = 1;\nSystem.out.println(a);", 2);
        finds("err", rule, file, "System.err.println(\"bad\");", 1);
        finds("print after a condition", rule, file, "if (a > 1) System.out.println(a);", 1);
        finds("err in a lambda", rule, file, "items.forEach(item -> System.err.print(item));", 1);
        finds("print after a string", rule, file, "String a = \"x // y\"; System.out.println(a);", 1);
        finds("print after a quote character", rule, file, "if (c == '\"') System.out.println(\"quote\");", 1);
        findsNothing("comment", rule, file, "// System.out.println(a);");
        findsNothing("comment after code", rule, file, "log.info(a); // System.out.println(a);");
        findsNothing("block comment", rule, file, "/*\n * System.out.println(a);\n */");
        findsNothing("text in a string", rule, file, "String a = \"System.out.println\";");
        findsNothing("text in a string with escaped quotes", rule, file, "String a = \"\\\"System.out.println(a)\\\"\";");
        findsNothing("other class", rule, file, "FileSystem.out.println(a);");
        findsNothing("logger", rule, file, "log.info(\"saved\");");
    }

    private static void formatInLog() {
        Rule rule = new FormatInLogRule();
        String file = "src/main/java/UserService.java";
        finds("log info with String.format", rule, file, "log.info(String.format(\"Order %s saved\", id));", 1);
        finds("logger debug with String.format", rule, file, "logger.debug(String.format(\"took %d ms\", ms));", 1);
        findsNothing("placeholder log", rule, file, "log.info(\"Order {} saved\", id);");
        findsNothing("standalone String.format", rule, file, "String text = String.format(\"Order %s saved\", id);");
        findsNothing("commented log", rule, file, "// log.info(String.format(\"Order %s saved\", id));");
        findsNothing("text in a string", rule, file, "String a = \"log.info(String.format(...))\";");
        same("skips test code", false, rule.checks("src/test/java/UserServiceTest.java"));
    }

    private static void enableWebMvc() {
        Rule rule = new EnableWebMvcRule();
        String file = "src/main/java/WebConfig.java";
        finds("MVC annotation", rule, file,
                "@Configuration\n@EnableWebMvc\npublic class WebConfig implements WebMvcConfigurer {}", 2);
        finds("MVC annotation beside another annotation", rule, file,
                "@Configuration @EnableWebMvc public class WebConfig {}", 1);
        finds("MVC annotation with parentheses", rule, file, "@EnableWebMvc()", 1);
        finds("MVC annotation after character literal", rule, file,
                "@Example('\"') @EnableWebMvc", 1);
        finds("qualified MVC annotation", rule, file,
                "@org.springframework.web.servlet.config.annotation.EnableWebMvc", 1);
        finds("MVC annotation after comment", rule, file,
                "/* comment\nplain prose\n*/ @EnableWebMvc", 3);
        finds("MVC annotation after literal", rule, file,
                "@Example(\"// /*\") @EnableWebMvc", 1);
        findsNothing("MVC import only", rule, file,
                "import org.springframework.web.servlet.config.annotation.EnableWebMvc;");
        findsNothing("MVC configurer only", rule, file,
                "@Configuration\npublic class WebConfig implements WebMvcConfigurer {}");
        findsNothing("MVC comment after code", rule, file, "@Configuration // @EnableWebMvc");
        findsNothing("MVC line comment", rule, file, "// @EnableWebMvc");
        findsNothing("MVC block comment", rule, file, "/*\n@EnableWebMvc\n*/");
        findsNothing("MVC inline comment", rule, file, "/* @EnableWebMvc */ @Configuration");
        findsNothing("MVC string literal", rule, file, "String example = \"@EnableWebMvc\";");
        findsNothing("MVC escaped quote", rule, file, "String example = \"\\\"@EnableWebMvc\\\"\";");
        findsNothing("MVC text block", rule, file, "String example = \"\"\"\n@EnableWebMvc\n\"\"\";");
        finds("MVC after text block", rule, file,
                "@Example(\"\"\"\n@EnableWebMvc\n\"\"\") @EnableWebMvc", 3);
        findsNothing("MVC text block escaped delimiter", rule, file,
                "String example = \"\"\"\n\\\"\"\"\n@EnableWebMvc\n\"\"\";");
        findsNothing("MVC similar annotation", rule, file, "@EnableWebMvcTest @EnableWebMvc$Other @my.EnableWebMvc");
        same("MVC checks Java", true, rule.checks(file));
        same("MVC skips test Java", false, rule.checks("src/test/java/WebConfig.java"));
        same("MVC skips non-Java", false, rule.checks("src/main/resources/example.txt"));
        Problem problem = rule.run(file, List.of("@EnableWebMvc")).get(0);
        same("MVC rule name", "enable-web-mvc", problem.rule());
        same("MVC diagnostic recommends keeping configurer", true,
                problem.message().contains("Remove the annotation and keep WebMvcConfigurer"));
    }

    private static void systemExit() {
        Rule rule = new SystemExitRule();
        String file = "src/main/java/UserService.java";
        finds("exit with a failure code", rule, file, "int a = 1;\nSystem.exit(1);", 2);
        finds("exit with zero", rule, file, "System.exit(0);", 1);
        finds("exit after a condition", rule, file, "if (bad) System.exit(2);", 1);
        findsNothing("comment", rule, file, "// System.exit(1);");
        findsNothing("comment after code", rule, file, "log.info(a); // System.exit(1);");
        findsNothing("block comment", rule, file, "/*\n * System.exit(1);\n */");
        findsNothing("text in a string", rule, file, "String a = \"System.exit(1)\";");
        findsNothing("spring application exit", rule, file, "SpringApplication.exit(context);");
        findsNothing("other class", rule, file, "FileSystem.exit(1);");
        same("skips test code", false, rule.checks("src/test/java/UserServiceTest.java"));
        same("checks service files", true, rule.checks(file));
    }

    private static void privateCacheable() {
        Rule rule = new PrivateCacheableRule();
        String file = "src/main/java/UserService.java";
        finds("cacheable on private", rule, file,
                "@Cacheable(\"users\")\nprivate User findUser(long id) { return null; }", 1);
        finds("cache put on private", rule, file,
                "@CachePut(\"users\")\nprivate User saveUser(User user) { return user; }", 1);
        finds("cache evict on private", rule, file,
                "@CacheEvict(\"users\")\nprivate void clearUsers() { }", 1);
        finds("same line", rule, file,
                "@Cacheable(\"users\") private User findUser(long id) { return null; }", 1);
        findsNothing("cacheable on public", rule, file,
                "@Cacheable(\"users\")\npublic User findUser(long id) { return null; }");
        findsNothing("no annotation", rule, file, "private User findUser(long id) { return null; }");
        same("skips test code", false, rule.checks("src/test/java/UserServiceTest.java"));
        same("checks service files", true, rule.checks(file));
    }

    private static void cacheableVoid() {
        Rule rule = new CacheableVoidRule();
        String file = "src/main/java/UserService.java";
        finds("cacheable on void", rule, file,
                "@Cacheable(\"users\")\npublic void refresh(Long id) { }", 1);
        finds("annotation between", rule, file,
                "@Cacheable(\"users\")\n@Transactional\npublic void refresh(Long id) { }", 1);
        finds("same line", rule, file,
                "@Cacheable(\"users\") public void refresh(Long id) { }", 1);
        findsNothing("cacheable returning a value", rule, file,
                "@Cacheable(\"users\")\npublic User find(Long id) { return null; }");
        findsNothing("cache evict on void", rule, file,
                "@CacheEvict(\"users\")\npublic void remove(Long id) { }");
        findsNothing("comment", rule, file,
                "// @Cacheable(\"users\")\npublic void refresh(Long id) { }");
        same("skips test code", false, rule.checks("src/test/java/UserServiceTest.java"));
        same("checks service files", true, rule.checks(file));
    }

        private static void openCors() {
        Rule rule = new OpenCorsRule();
        String file = "src/main/java/UserController.java";
        finds("bare annotation", rule, file, "@CrossOrigin\npublic class UserController {}", 1);
        finds("star value", rule, file, "@CrossOrigin(\"*\")", 1);
        finds("star origins", rule, file, "@CrossOrigin(origins = \"*\")", 1);
        finds("star among origins", rule, file,
                "@CrossOrigin(origins = {\"https://example.com\", \"*\"})", 1);
        finds("no origins named", rule, file, "@CrossOrigin(allowedHeaders = \"*\")", 1);
        findsNothing("specific origin", rule, file, "@CrossOrigin(origins = \"https://example.com\")");
        findsNothing("specific origins", rule, file,
                "@CrossOrigin(origins = {\"https://example.com\", \"https://app.example.com\"})");
        findsNothing("unnamed specific origin", rule, file, 
                             "@CrossOrigin(\"https://example.com\")");
        findsNothing("unnamed specific origins", rule, file,
                             "@CrossOrigin({\"https://a.example\", \"https://b.example\"})");
        findsNothing("comment", rule, file, "// @CrossOrigin");
        findsNothing("any header from one origin", rule, file,
                "@CrossOrigin(origins = \"https://example.com\", allowedHeaders = \"*\")");
        findsNothing("origin over several lines", rule, file,
                "@CrossOrigin(\n        origins = \"https://example.com\",\n        allowedHeaders = {\"*\"})");
        findsNothing("origin from a property", rule, file, "@CrossOrigin(\"${app.origin}\")");
        findsNothing("in a string", rule, file, "String text = \"@CrossOrigin is not effective\";");
        finds("star over several lines", rule, file,
                "@CrossOrigin(\n        origins = \"*\",\n        maxAge = 3600)", 1);
        finds("only methods and age", rule, file,
                "@CrossOrigin(methods = {RequestMethod.GET, RequestMethod.PUT}, maxAge = 3600)", 1);
        same("skips test java files", false, rule.checks("src/test/java/UserControllerTest.java"));
        }

    private static void databaseWithoutSsl() {
        Rule rule = new DatabaseWithoutSslRule();
        String file = "src/main/resources/application.properties";
        finds("useSSL=false", rule, file, "spring.datasource.url=jdbc:mysql://db.example.com:3306/app?useSSL=false", 1);
        finds("sslmode=disable", rule, file, "spring.datasource.url=jdbc:postgresql://db.example.com:5432/app?sslmode=disable", 1);
        finds("yaml url", rule, "src/main/resources/application.yml", "spring:\n  datasource:\n    url: jdbc:postgresql://db.example.com/app?ssl=false", 3);
        findsNothing("ssl on", rule, file, "spring.datasource.url=jdbc:postgresql://db.example.com/app?sslmode=require");
        findsNothing("no ssl setting", rule, file, "spring.datasource.url=jdbc:postgresql://db.example.com/app");
        findsNothing("localhost", rule, file, "spring.datasource.url=jdbc:postgresql://localhost:5432/app?sslmode=disable");
        findsNothing("127.0.0.1", rule, file, "spring.datasource.url=jdbc:mysql://127.0.0.1:3306/app?useSSL=false");
        findsNothing("comment", rule, file, "# spring.datasource.url=jdbc:mysql://db.example.com/app?useSSL=false");
        same("checks application yaml", true, rule.checks("src/main/resources/application.yml"));
        same("skips test config", false, rule.checks("src/test/resources/application.properties"));
    }

    private static void swaggerInProd() {
        Rule rule = new SwaggerInProdRule();
        String prod = "src/main/resources/application-prod.properties";
        finds("swagger on in prod", rule, prod, "springdoc.swagger-ui.enabled=true", 1);
        finds("production profile", rule, "src/main/resources/application-production.properties", "springdoc.swagger-ui.enabled = true", 1);
        findsNothing("swagger off in prod", rule, prod, "springdoc.swagger-ui.enabled=false");
        findsNothing("comment", rule, prod, "# springdoc.swagger-ui.enabled=true");
        same("skips default settings", false, rule.checks("src/main/resources/application.properties"));
        same("skips dev profile", false, rule.checks("src/main/resources/application-dev.properties"));
        same("checks prod profile", true, rule.checks(prod));
    }

    private static void profileInProfileFile() {
        Rule rule = new ProfileInProfileFileRule();
        String properties = "src/main/resources/application-prod.properties";
        String yaml = "src/main/resources/application-staging-eu.yaml";

        finds("active profile in properties", rule, properties, "spring.profiles.active=prod", 1);
        finds("active profile with colon", rule, properties, "  spring.profiles.active : prod", 1);
        finds("active profile with whitespace separator", rule, properties, "spring.profiles.active prod", 1);
        findsNothing("commented property", rule, properties, "# spring.profiles.active=prod\n! spring.profiles.active=prod");
        findsNothing("similar setting", rule, properties, "spring.profiles.active-extra=prod");
        findsNothing("default properties can activate profiles", rule, "application.properties", "spring.profiles.active=prod");

        finds("active profile in nested YAML", rule, yaml, "spring:\n  profiles:\n    active: prod", 3);
        finds("active profile in dotted YAML", rule, yaml, "spring.profiles.active: prod", 1);
        finds("active profile in mixed YAML", rule, yaml, "spring:\n  profiles.active: prod", 2);
        finds("active profile in quoted YAML", rule, yaml, "'spring.profiles':\n  \"active\": prod", 2);
        finds("active profile with YAML comment", rule, "application-dev.yml", "spring: # settings\n  profiles:\n    active: dev # comment", 3);
        findsNothing("commented YAML", rule, yaml, "spring:\n  profiles:\n    # active: prod");
        findsNothing("unrelated active key", rule, yaml, "service:\n  profiles:\n    active: prod");
        findsNothing("YAML stack resets at sibling", rule, yaml, "spring:\n  profiles:\n    default: dev\nservice:\n  active: true");
        findsNothing("YAML stack resets across documents", rule, yaml, "spring:\n  profiles:\n---\nactive: false");
        findsNothing("YAML block scalar text", rule, yaml, "description: |\n  spring:\n    profiles:\n      active: prod");
        findsNothing("YAML document marker inside scalar", rule, yaml, "description: |\n  ---\n  spring:\n    profiles:\n      active: prod");
        findsNothing("default YAML can activate profiles", rule, "application.yml", "spring:\n  profiles:\n    active: prod");

        same("checks profile properties", true, rule.checks(properties));
        same("checks profile YAML", true, rule.checks(yaml));
        same("checks short YAML extension", true, rule.checks("application-dev.yml"));
        same("skips default properties", false, rule.checks("application.properties"));
        same("skips default YAML", false, rule.checks("application.yaml"));
        same("skips backup config", false, rule.checks("application-prod.properties.bak"));
        same("skips unrelated config", false, rule.checks("service-prod.yml"));
    }

    private static void skipsBuildFolders() throws IOException {
        Path root = Files.createTempDirectory("spring-check-");
        try {
            Path source = root.resolve("src/main/java/Example.java");
            Files.createDirectories(source.getParent());
            Files.writeString(source, "System.out.println(1);");
            for (String folder : List.of("target", "build", "node_modules")) {
                Path directory = Files.createDirectory(root.resolve(folder));
                Files.copy(source, directory.resolve(source.getFileName()));
            }

            List<Path> reported = Main.check(root).stream().map(problem -> Path.of(problem.file())).toList();
            same("skips build folders", List.of(source), reported);
        } finally {
            try (var paths = Files.walk(root)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    private static void inlineIgnore() throws IOException {
        Path root = Files.createTempDirectory("spring-check-ignore-");
        try {
            Path javaFile = root.resolve("src/main/java/Example.java");
            Files.createDirectories(javaFile.getParent());
            Files.writeString(javaFile,
                    "System.out.println(\"Starting\"); // spring-check:ignore\n"
                            + "System.out.println(\"Flagged\");\n");

            Path propsFile = root.resolve("src/main/resources/application.properties");
            Files.createDirectories(propsFile.getParent());
            Files.writeString(propsFile,
                    "app.demo.password=demo # spring-check:ignore\n"
                            + "app.real.password=secret\n");

            List<String> reported = Main.check(root).stream()
                    .map(p -> Path.of(p.file()).getFileName() + ":" + p.line())
                    .toList();
            same("inline ignore skips marked lines",
                    List.of("Example.java:2", "application.properties:2"), reported);
        } finally {
            try (var paths = Files.walk(root)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    private static void fileIgnore() throws IOException {
        Path root = Files.createTempDirectory("spring-check-ignore-file-");
        try {
            Path javaFile = root.resolve("Example.java");
            String print = "System.out.println(\"Flagged\");\n";
            String marker = "// spring-check:ignore-file\n";

            // A file-wide marker also skips problems on preceding lines.
            Files.writeString(javaFile, marker + print);
            same("file ignore on line 1", List.of(), Main.check(javaFile));
            Files.writeString(javaFile, print + "\n".repeat(8) + marker + print);
            same("file ignore on line 10", List.of(), Main.check(javaFile));
            Files.writeString(javaFile, print + "\n".repeat(9) + marker + print);
            same("file ignore on line 11 does not apply", List.of(1, 12),
                    Main.check(javaFile).stream().map(Problem::line).toList());

            Files.writeString(javaFile, "\n".repeat(10) + print.stripTrailing()
                    + " // spring-check:ignore-file\n");
            same("late file marker is not an inline ignore", List.of(11),
                    Main.check(javaFile).stream().map(Problem::line).toList());
            Files.writeString(javaFile, "System.out.println(\"// spring-check:ignore-file\");\n" + print);
            same("file marker in a string is not a directive", List.of(1, 2),
                    Main.check(javaFile).stream().map(Problem::line).toList());

            Path propsFile = root.resolve("application.properties");
            Files.writeString(propsFile, "  # spring-check:ignore-file\napp.real.password=secret\n");
            same("file ignore in properties", List.of(), Main.check(propsFile));
            Path yamlFile = root.resolve("application.yml");
            Files.writeString(yamlFile, "# spring-check:ignore-file\nserver.error.include-stacktrace: always\n");
            same("file ignore in YAML", List.of(), Main.check(yamlFile));

            Files.writeString(javaFile, print);
            same("file ignore does not affect other files", List.of("Example.java:1"),
                    Main.check(root).stream()
                            .map(p -> Path.of(p.file()).getFileName() + ":" + p.line()).toList());
        } finally {
            try (var paths = Files.walk(root)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    private static void projectConfig() throws IOException {
        same("no lines disable nothing", Set.of(), ProjectConfig.parse(List.of()));
        same("one rule", Set.of("system-out"), ProjectConfig.parse(List.of("disable=system-out")));
        same("two rules", Set.of("system-out", "field-injection"),
                ProjectConfig.parse(List.of("disable=system-out,field-injection")));
        same("spaces around = and commas", Set.of("system-out", "field-injection"),
                ProjectConfig.parse(List.of("  disable = system-out ,  field-injection  ")));
        same("comments and blank lines", Set.of("system-out"),
                ProjectConfig.parse(List.of("# why", "", "   ", "disable=system-out", "# more")));
        same("several disable lines add up", Set.of("system-out", "field-injection"),
                ProjectConfig.parse(List.of("disable=system-out", "disable=field-injection")));
        same("disable with nothing after it disables nothing", Set.of(), ProjectConfig.parse(List.of("disable=")));
        same("unknown rule", "line 2: unknown rule 'system-outt'. Run --list-rules to see the names.",
                parseError(List.of("# note", "disable=system-outt")));
        same("unrecognised line", "line 1: 'disabel=x' is not a setting. "
                + "Write disable=rule-name, or start the line with # for a comment.",
                parseError(List.of("disabel=x")));
        same("comment after a setting is an unknown rule", "line 1: unknown rule 'system-out # why'. "
                + "Run --list-rules to see the names.", parseError(List.of("disable=system-out # why")));

        Path folder = Files.createTempDirectory("spring-check-config-");
        try {
            same("no file: nothing is disabled", Set.of(), ProjectConfig.disabledRules(folder));

            Path source = folder.resolve("src/main/java/UserService.java");
            Files.createDirectories(source.getParent());
            Files.writeString(source, "class UserService {\n"
                    + "    void run() {\n"
                    + "        System.out.println(\"start\");\n"
                    + "        try {\n"
                    + "            save();\n"
                    + "        } catch (Exception e) {\n"
                    + "            e.printStackTrace();\n"
                    + "        }\n"
                    + "    }\n"
                    + "}\n");
            same("without a file both rules run", List.of("print-stack-trace", "system-out"), rulesFound(folder));

            Path config = folder.resolve(".spring-check");
            Files.writeString(config, "# this project does not print\ndisable=system-out\n");
            same("disabled rule is gone and the other is still reported", List.of("print-stack-trace"),
                    rulesFound(folder));
            same("a single file ignores the folder's file", List.of("print-stack-trace", "system-out"),
                    rulesFound(source));

            Files.writeString(config, "\uFEFFdisable=system-out\n");
            same("byte order mark is skipped", Set.of("system-out"), ProjectConfig.disabledRules(folder));
            Files.write(config, new byte[] {(byte) 0xFF, 'd', 'i', 's'});
            same("not UTF-8 is an error", config + ": not valid UTF-8 text.", configError(folder));
            Files.writeString(config, "disabel=x\n");
            same("config error names the file", config + ": line 1: 'disabel=x' is not a setting. "
                    + "Write disable=rule-name, or start the line with # for a comment.", configError(folder));
        } finally {
            deleteTree(folder);
        }
    }

    private static List<String> rulesFound(Path folder) throws IOException {
        return Main.check(folder).stream().map(Problem::rule).distinct().sorted().toList();
    }

    private static String parseError(List<String> lines) {
        try {
            ProjectConfig.parse(lines);
            return "no error";
        } catch (IllegalArgumentException error) {
            return error.getMessage();
        }
    }

    private static String configError(Path folder) throws IOException {
        try {
            ProjectConfig.disabledRules(folder);
            return "no error";
        } catch (ProjectConfig.ConfigException error) {
            return error.getMessage();
        }
    }

    private static void deleteTree(Path root) throws IOException {
        try (var paths = Files.walk(root)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }

    private static void countByRule() {
        Map<String, Integer> counts = Main.countByRule(List.of(
                new Problem("A.java", 1, "system-out", "Print"),
                new Problem("A.java", 2, "field-injection", "Injection"),
                new Problem("B.java", 3, "system-out", "Print")));
        same("counts problems across files", Map.of("field-injection", 1, "system-out", 2), counts);
        same("rules in alphabetical order", List.of("field-injection", "system-out"), List.copyOf(counts.keySet()));
        same("no counts without problems", Map.of(), Main.countByRule(List.of()));
    }

    private static void output() {
        Problem problem = new Problem("a,b.java", 3, "system-out", "50% done");
        same("text output", "a,b.java:3 [system-out] 50% done", Main.text(problem));
        same("GitHub output", "::error file=a%2Cb.java,line=3,title=system-out::50%25 done", Main.annotation(problem));
    }

    private static void jsonOutput() {
        same("empty result is an empty array", "[]", JsonOutput.problems(List.of()));
        same("two problems",
                "[\n"
                        + "  {\"file\": \"src/A.java\", \"line\": 3, \"rule\": \"system-out\", \"message\": \"Use a logger.\"},\n"
                        + "  {\"file\": \"src/B.java\", \"line\": 6, \"rule\": \"hardcoded-secret\", \"message\": \"Read it.\"}\n"
                        + "]",
                JsonOutput.problems(List.of(
                        new Problem("src/A.java", 3, "system-out", "Use a logger."),
                        new Problem("src/B.java", 6, "hardcoded-secret", "Read it."))));
        same("quote in a message",
                "[\n  {\"file\": \"A.java\", \"line\": 1, \"rule\": \"system-out\", \"message\": \"Say \\\"hi\\\"\"}\n]",
                JsonOutput.problems(List.of(new Problem("A.java", 1, "system-out", "Say \"hi\""))));
        same("quote", "\"say \\\"hi\\\"\"", JsonOutput.quote("say \"hi\""));
        same("backslash", "\"C:\\\\temp\"", JsonOutput.quote("C:\\temp"));
        same("short escapes", "\"\\t\\n\\r\\b\\f\"", JsonOutput.quote("" + '\t' + '\n' + '\r' + '\b' + '\f'));
        same("other control characters", "\"\\u0001\\u001f\"", JsonOutput.quote("" + (char) 1 + (char) 0x1f));
        same("non-ASCII is kept", "\"caf\u00e9\"", JsonOutput.quote("caf\u00e9"));
        StringBuilder controls = new StringBuilder();
        for (char c = 0; c < 0x20; c++) {
            controls.append(c);
        }
        same("no control character is left raw", false,
                JsonOutput.quote(controls.toString()).chars().anyMatch(c -> c < 0x20));
        same("rule names", "[\n  \"a\",\n  \"b\"\n]", JsonOutput.names(List.of("a", "b")));
    }

    private static void sarifOutput() {
        Path base = Path.of("").toAbsolutePath();
        String empty = SarifOutput.log(List.of(), base);
        same("log starts with schema and version", true, empty.startsWith(
                "{\n  \"$schema\": \"https://json.schemastore.org/sarif-2.1.0.json\",\n  \"version\": \"2.1.0\",\n  \"runs\": ["));
        same("log names the tool", true, empty.contains("\"name\": \"spring-check\""));
        same("empty log has an empty results array", true, empty.contains("\"results\": []"));
        same("one rule per registered rule", Rules.all().size(), occurrences(empty, "\"shortDescription\""));
        for (Rule rule : Rules.all()) {
            same("rule " + rule.name() + " is listed", true,
                    empty.contains("{\"id\": \"" + rule.name() + "\", \"shortDescription\""));
        }

        same("rule title comes from its name", "Field injection", SarifOutput.title("field-injection"));

        Problem first = new Problem(base.resolve("src/main/java/A.java").toString(), 3, "system-out", "Use a logger.");
        Problem second = new Problem("src/main/resources/application.properties", 6, "hardcoded-secret", "Read \"it\" now");
        String two = SarifOutput.log(List.of(first, second), base);
        same("one result per problem", 2, occurrences(two, "\"ruleId\""));
        same("result with its location", true, two.contains("{\"ruleId\": \"system-out\", \"level\": \"warning\", "
                + "\"message\": {\"text\": \"Use a logger.\"}, \"locations\": [{\"physicalLocation\": "
                + "{\"artifactLocation\": {\"uri\": \"src/main/java/A.java\"}, \"region\": {\"startLine\": 3}}}]}"));
        same("message quotes are escaped", true, two.contains("\"text\": \"Read \\\"it\\\" now\""));
        same("second location", true, two.contains(
                "\"uri\": \"src/main/resources/application.properties\"}, \"region\": {\"startLine\": 6}"));

        same("relative path", "src/main/java/A.java", SarifOutput.uri("src/main/java/A.java", base));
        same("leading ./ is removed", "src/A.java", SarifOutput.uri("./src/A.java", base));
        same("absolute path inside the folder", "src/A.java", SarifOutput.uri(base.resolve("src/A.java").toString(), base));
        same("backslashes become slashes", "src/A.java", SarifOutput.uri("src\\A.java", base));
        // A double quote cannot be part of a Windows filename, so Path.of rejects it there
        // before the encoding can run. Spaces, #, % and non-ASCII exercise the encoding on
        // every platform; the quote case only runs where the filesystem allows it.
        String encoded = SarifOutput.uri("my dir/a #b % \u00e9.java", base);
        same("spaces, # % and non-ASCII are percent-encoded", "my%20dir/a%20%23b%20%25%20%C3%A9.java", encoded);
        same("encoded uri is a valid URI", encoded, URI.create(encoded).toString());
        if (!System.getProperty("os.name").startsWith("Windows")) {
            same("quotes are percent-encoded", "my%20dir/a%20%22b%22%20%C3%A9.java",
                    SarifOutput.uri("my dir/a \"b\" \u00e9.java", base));
        }
        same("path outside the folder keeps ..", "../other/A.java",
                SarifOutput.uri(base.resolve("../other/A.java").toString(), base));
    }

    private static int occurrences(String text, String part) {
        int count = 0;
        for (int at = text.indexOf(part); at >= 0; at = text.indexOf(part, at + part.length())) {
            count++;
        }
        return count;
    }

    private static void arguments() {
        same("no options", new Main.Arguments("text", false, false, ".", null), Main.parse(new String[0]));
        same("folder", new Main.Arguments("text", false, false, "proj", null), Main.parse(new String[] {"proj"}));
        same("format before the folder", new Main.Arguments("json", false, false, "proj", null),
                Main.parse(new String[] {"--format", "json", "proj"}));
        same("format after the folder", new Main.Arguments("json", false, false, "proj", null),
                Main.parse(new String[] {"proj", "--format", "json"}));
        same("format text is the default", new Main.Arguments("text", false, false, "proj", null),
                Main.parse(new String[] {"--format", "text", "proj"}));
        same("list rules with json", new Main.Arguments("json", true, false, ".", null),
                Main.parse(new String[] {"--list-rules", "--format", "json"}));
        same("json with list rules after it", new Main.Arguments("json", true, false, ".", null),
                Main.parse(new String[] {"--format", "json", "--list-rules"}));
        same("list rules after the folder is ignored", new Main.Arguments("text", false, false, "proj", null),
                Main.parse(new String[] {"proj", "--list-rules"}));
        same("extra folder is ignored", new Main.Arguments("text", false, false, "proj", null),
                Main.parse(new String[] {"proj", "other"}));
        same("format with no value", "--format needs a value: text, json or sarif.", usageError("--format"));
        same("format before another option", "--format needs a value: text, json or sarif.",
                usageError("--format", "--list-rules"));
        same("sarif format", new Main.Arguments("sarif", false, false, "proj", null),
                Main.parse(new String[] {"--format", "sarif", "proj"}));
        same("list rules with sarif is an error", "--list-rules does not take --format sarif. Use text or json.",
                usageError("--list-rules", "--format", "sarif"));
        same("sarif with list rules after it is an error",
                "--list-rules does not take --format sarif. Use text or json.",
                usageError("--format", "sarif", "--list-rules"));
        same("format given twice", "--format is given more than once.",
                usageError("--format", "json", "--format", "text"));
        same("unknown format", "Unknown format 'xml'. Use text, json or sarif.", usageError("--format", "xml", "proj"));
        same("format with equals sign", "Unknown option '--format=json'.", usageError("--format=json", "proj"));
        same("unknown option", "Unknown option '--bogus'.", usageError("--bogus"));
        same("version", new Main.Arguments("text", false, true, ".", null),
                Main.parse(new String[] {"--version"}));
        same("version after the folder", new Main.Arguments("text", false, true, "proj", null),
                Main.parse(new String[] {"proj", "--version"}));
        same("version with other options", new Main.Arguments("json", true, true, "proj", null),
                Main.parse(new String[] {"--format", "json", "--list-rules", "proj", "--version"}));
    }

    private static void version() throws IOException {
        Path dir = Files.createTempDirectory("spring-check-version");
        Files.writeString(dir.resolve("Demo.java"), "class Demo { void run() { System.out.println(1); } }");
        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(captured));
            Main.main(new String[] {"--version", dir.toString()});
            Main.main(new String[] {dir.toString(), "--version"});
            Main.main(new String[] {"--format", "json", "--list-rules", dir.toString(), "--version"});
        } finally {
            System.setOut(original);
        }
        same("version prints one line and scans nothing, even with other arguments",
                "spring-check 0.5.0\nspring-check 0.5.0\nspring-check 0.5.0\n",
                captured.toString().replace("\r\n", "\n"));
    }

    private static void changedSince() throws IOException {
        same("ref after folder", new Main.Arguments("json", false, false, "app", "origin/main"),
                Main.parse(new String[] {"app", "--changed-since", "origin/main", "--format", "json"}));
        same("missing ref", "--changed-since needs a Git ref.", usageError("--changed-since"));
        same("option as ref", "--changed-since needs a Git ref.", usageError("--changed-since", "--output=x"));
        same("repeated ref", "--changed-since is given more than once.",
                usageError("--changed-since", "HEAD", "--changed-since", "HEAD"));

        Path root = Files.createTempDirectory("changed-since");
        try {
            String code = "System.out.println(1);";
            Path changed = Files.writeString(root.resolve("New File.java"), code);
            Files.writeString(root.resolve("Old.java"), code);
            Path build = Files.createDirectory(root.resolve("build"));
            Path generated = Files.writeString(build.resolve("Generated.java"), code);
            Set<Path> paths = Set.of(changed, generated, root.resolve("Deleted.java"));
            same("only changed source files", Main.check(changed), Main.check(root, paths));
            same("clean tree", List.of(), Main.check(root, Set.of()));
            same("unchanged single file", List.of(), Main.check(changed, Set.of()));
        } finally {
            deleteTree(root);
        }
    }

    private static String usageError(String... args) {
        try {
            Main.parse(args);
            return "no error";
        } catch (IllegalArgumentException error) {
            return error.getMessage();
        }
    }

    private static void finds(String name, Rule rule, String file, String code, int line) {
        same(name, List.of(line), linesFound(rule, file, code));
    }

    private static void findsNothing(String name, Rule rule, String file, String code) {
        same(name, List.of(), linesFound(rule, file, code));
    }

    private static List<Integer> linesFound(Rule rule, String file, String code) {
        return rule.run(file, Arrays.asList(code.split("\n"))).stream().map(Problem::line).toList();
    }

    private static void same(String name, Object expected, Object actual) {
        if (expected.equals(actual)) {
            passed++;
        } else {
            failed++;
            System.out.println("FAILED " + name + ": expected " + expected + " but got " + actual);
        }
    }

    private static void emptyCatch() {
        Rule rule = new EmptyCatchRule();
        String file = "src/main/java/UserService.java";

        finds("empty single-line catch", rule, file,
                "} catch (Exception e) {}", 1);

        finds("empty multiline catch", rule, file,
                "} catch (Exception e) {\n}", 1);

        findsNothing("non-empty catch", rule, file,
                "} catch (Exception e) {\n"
                        + "log.error(\"Could not save user\", e);\n}");
        findsNothing("incomplete catch at end of file", rule, file,
                "} catch (Exception e) {");
        findsNothing("commented catch", rule, file,
                "// catch (Exception e) {}");

    }

    private static void catchThrowable() {
        Rule rule = new CatchThrowableRule();
        String file = "src/main/java/UserService.java";

        finds("catch Throwable", rule, file, "} catch (Throwable t) {", 1);
        finds("catch final Throwable", rule, file, "catch (final Throwable e) {", 1);
        findsNothing("catch Exception", rule, file, "} catch (Exception e) {");
        findsNothing("commented catch Throwable", rule, file, "// catch (Throwable t)");
        findsNothing("custom Throwable-named type", rule, file, "} catch (MyThrowable t) {");
        same("skips test files", false, rule.checks("src/test/java/UserServiceTest.java"));
    }

    private static void openRequests() {
        Rule rule = new OpenRequestsRule();
        String file = "src/main/java/SecurityConfig.java";

        finds("same-line anyRequest permitAll", rule, file, ".anyRequest().permitAll()", 1);
        finds("lambda style anyRequest permitAll", rule, file,
                "http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());", 1);
        finds("multiline anyRequest permitAll", rule, file,
                "auth.anyRequest()\n    .permitAll();", 1);
        findsNothing("authenticated", rule, file, ".anyRequest().authenticated()");
        findsNothing("specific route permitAll", rule, file, ".requestMatchers(\"/login\").permitAll()");
        findsNothing("specific route multiline permitAll", rule, file,
                ".requestMatchers(\"/public/**\")\n    .permitAll()");
        findsNothing("commented line", rule, file, "// .anyRequest().permitAll()");
        same("skips test files", false, rule.checks("src/test/java/SecurityConfigTest.java"));
    }

    private static void h2Console() {
        Rule rule = new H2ConsoleRule();
        String file = "src/main/resources/application.properties";
        finds("console enabled", rule, file, "spring.h2.console.enabled=true", 1);
        finds("web allow others", rule, file, "spring.h2.console.settings.web-allow-others=true", 1);
        finds("console enabled with spaces and capital true", rule, file, "spring.h2.console.enabled = TRUE", 1);
        findsNothing("console disabled", rule, file, "spring.h2.console.enabled=false");
        findsNothing("commented console", rule, file, "# spring.h2.console.enabled=true");
        findsNothing("other h2 setting", rule, file, "spring.h2.console.path=/h2-console");
        same("checks properties", true, rule.checks(file));
        same("skips yaml", false, rule.checks("src/main/resources/application.yml"));
        same("skips test settings", false, rule.checks("src/test/resources/application.properties"));
    }

    private static void actuatorShowValues() {
        Rule rule = new ActuatorShowValuesRule();
        String properties = "src/main/resources/application.properties";
        String yaml = "src/main/resources/application.yml";
        finds("env show-values always", rule, properties,
                "management.endpoint.env.show-values=ALWAYS", 1);
        finds("configprops show-values always", rule, properties,
                "management.endpoint.configprops.show-values=always", 1);
        finds("env show-values always in nested yaml", rule, yaml,
                "management:\n  endpoint:\n    env:\n      show-values: always", 4);
        finds("configprops show-values always in nested yaml", rule, yaml,
                "management:\n  endpoint:\n    configprops:\n      show-values: ALWAYS", 4);
        findsNothing("env show-values when authorized", rule, properties,
                "management.endpoint.env.show-values=WHEN_AUTHORIZED");
        findsNothing("configprops show-values never", rule, properties,
                "management.endpoint.configprops.show-values=never");
        findsNothing("yaml show-values when authorized", rule, yaml,
                "management:\n  endpoint:\n    env:\n      show-values: when_authorized");
        same("checks properties", true, rule.checks(properties));
        same("checks yaml", true, rule.checks(yaml));
        same("skips test settings", false, rule.checks("src/test/resources/application.properties"));
        same("skips java files", false, rule.checks("src/main/java/App.java"));
    }

    private static void openInView() {
        Rule rule = new OpenInViewRule();
        String file = "src/main/resources/application.properties";
        finds("open in view in properties", rule, file, "spring.jpa.open-in-view=true", 1);
        finds("open in view in nested yaml", rule, "application.yml",
                "spring:\n  jpa:\n    open-in-view: true", 3);
        finds("open in view on one yaml line", rule, "application-prod.yaml",
                "spring.jpa.open-in-view: \"true\" # todo", 1);
        findsNothing("open in view off", rule, file, "spring.jpa.open-in-view=false");
        findsNothing("open in view off in yaml", rule, "application.yml", "    open-in-view: false");
        findsNothing("commented open in view", rule, file, "#spring.jpa.open-in-view=true");
        findsNothing("other jpa setting", rule, file, "spring.jpa.show-sql=true");
        same("checks yaml", true, rule.checks("src/main/resources/application.yaml"));
        same("skips test settings", false, rule.checks("src/test/resources/application.properties"));
        same("skips java", false, rule.checks("src/main/java/Application.java"));
    }

    private static void circularReferences() {
        Rule rule = new CircularReferencesRule();
        String file = "src/main/resources/application.properties";
        String yaml = "src/main/resources/application-prod.yaml";
        String key = "spring.main.allow-circular-references";
        finds("circular references enabled", rule, file, "server.port=8080\n" + key + "=true", 2);
        finds("circular property with spaces", rule, file, key + " = TRUE ", 1);
        finds("circular property with colon", rule, file, key + ":true", 1);
        finds("circular property with whitespace delimiter", rule, file, key + " true", 1);
        findsNothing("circular property false", rule, file, key + "=false");
        findsNothing("circular property comment", rule, file, "# " + key + "=true\n!" + key + "=true");
        findsNothing("circular property prefix", rule, file, "other." + key + "=true");
        findsNothing("circular property suffix", rule, file, key + "-extra=true");
        findsNothing("circular property value text", rule, file, key + "=true # not a properties comment");
        findsNothing("circular property continuation", rule, file, "note=example\\\n" + key + "=true");
        finds("circular property after escaped backslash", rule, file, "note=example\\\\\n" + key + "=true", 2);
        finds("circular property after comment", rule, file, "# comment\\\n" + key + "=true", 2);
        finds("circular nested yaml", rule, yaml, "spring:\n  main:\n    allow-circular-references: true", 3);
        finds("circular nested yaml comments and spaces", rule, yaml,
                "spring : # settings\n  # comment\n  main :\n\n    allow-circular-references :  \"TRUE\" # migration", 5);
        finds("circular dotted yaml", rule, yaml, key + ": true", 1);
        finds("circular partly dotted yaml", rule, yaml, "spring.main:\n  allow-circular-references: 'true'", 2);
        finds("circular dotted child yaml", rule, yaml, "spring:\n  main.allow-circular-references: true", 2);
        finds("circular yaml after unrelated sibling", rule, yaml,
                "spring:\n  other:\n    allow-circular-references: true\n  main:\n    allow-circular-references: true", 5);
        findsNothing("circular yaml false", rule, yaml, "spring:\n  main:\n    allow-circular-references: false");
        findsNothing("circular yaml value comment", rule, yaml, key + ": # true");
        findsNothing("circular yaml glued comment", rule, yaml, key + ": true#text");
        findsNothing("circular yaml comment", rule, yaml, "# " + key + ": true");
        findsNothing("circular yaml nested comment", rule, yaml, "spring:\n  main:\n    # allow-circular-references: true");
        findsNothing("circular yaml unrelated parent", rule, yaml, "other:\n  main:\n    allow-circular-references: true");
        findsNothing("circular dotted key under unrelated parent", rule, yaml, "other:\n  " + key + ": true");
        findsNothing("circular yaml root leaf", rule, yaml, "allow-circular-references: true");
        findsNothing("circular yaml dedented parent", rule, yaml, "spring:\n  main:\n  allow-circular-references: true");
        findsNothing("circular yaml no key across documents", rule, yaml,
                "spring:\n  main:\n--- # next document\nallow-circular-references: true");
        same("circular references in separate documents", List.of(1, 5), linesFound(rule, yaml,
                key + ": true\n---\nspring:\n  main:\n    allow-circular-references: true"));
        findsNothing("circular yaml literal block", rule, yaml, "description: |\n  " + key + ": true");
        findsNothing("circular yaml folded scalar", rule, yaml, "spring:\n  main: >\n    allow-circular-references: true");
        findsNothing("circular yaml unsupported sequence", rule, yaml, "examples:\n  - spring:\n      main:\n        allow-circular-references: true");
        findsNothing("circular yaml quoted unrelated key", rule, yaml, "\"example\":\n  " + key + ": true");
        finds("circular yaml after scalar block", rule, yaml, "description: |\n  " + key + ": true\n" + key + ": true", 3);
        same("circular checks properties", true, rule.checks(file));
        same("circular checks yaml profile", true, rule.checks(yaml));
        same("circular checks bootstrap yml", true, rule.checks("config/bootstrap-dev.yml"));
        same("circular skips test settings", false, rule.checks("src/test/resources/application.properties"));
        same("circular skips test yaml", false, rule.checks("src/test/resources/application.yaml"));
        same("circular skips unrelated yaml", false, rule.checks("config/other.yaml"));
        same("circular skips Java", false, rule.checks("src/main/java/Application.java"));
    }

    private static void beanOverriding() {
        Rule rule = new BeanOverridingRule();
        String file = "src/main/resources/application.properties";
        String key = "spring.main.allow-bean-definition-overriding";
        finds("bean overriding enabled", rule, file, "server.port=8080\n" + key + "=true", 2);
        finds("bean overriding with spaces", rule, file, "  " + key + " = TRUE ", 1);
        finds("bean overriding with colon", rule, file, key + ": true", 1);
        finds("bean overriding with whitespace separator", rule, file, key + "\ttrue", 1);
        findsNothing("bean overriding disabled", rule, file, key + "=false");
        findsNothing("bean overriding commented out", rule, file, "# " + key + "=true\n!" + key + "=true");
        findsNothing("bean overriding similar keys", rule, file, "other." + key + "=true\n" + key + "-extra=true");
        findsNothing("bean overriding invalid value", rule, file, key + "=truex");
        findsNothing("bean overriding with trailing text", rule, file, key + "=true # example");
        findsNothing("bean overriding in continued value", rule, file, "note=example\\\n" + key + "=true");
        finds("bean overriding after escaped backslash", rule, file, "note=example\\\\\n" + key + "=true", 2);
        finds("bean overriding after comment", rule, file, "# example\\\n" + key + "=true", 2);
        same("checks application properties", true, rule.checks(file));
        same("checks profile properties", true, rule.checks("config/application-prod.properties"));
        same("checks bootstrap properties", true, rule.checks("bootstrap.properties"));
        same("skips bean overriding in tests", false, rule.checks("src/test/resources/application.properties"));
        same("skips other properties", false, rule.checks("config/other.properties"));
        same("skips bean overriding in yaml", false, rule.checks("application.yaml"));
        same("skips bean overriding in yml", false, rule.checks("bootstrap-dev.yml"));
    }

    private static void healthDetails() {
        Rule rule = new HealthDetailsRule();
        String file = "src/main/resources/application.properties";
        finds("health details always", rule, file,
                "management.endpoint.health.show-details=always", 1);
        finds("health details always in nested yaml", rule, "application.yml",
                "management:\n  endpoint:\n    health:\n      show-details: always", 4);
        finds("health details on one yaml line", rule, "application-prod.yaml",
                "show-details: \"always\" # todo", 1);
        findsNothing("health details when authorized", rule, file,
                "management.endpoint.health.show-details=when-authorized");
        findsNothing("health details never", rule, file,
                "management.endpoint.health.show-details=never");
        findsNothing("health details when authorized in yaml", rule, "application.yml",
                "      show-details: when-authorized");
        findsNothing("commented health details", rule, file,
                "#management.endpoint.health.show-details=always");
        same("checks yaml", true, rule.checks("src/main/resources/application.yaml"));
        same("skips test settings", false, rule.checks("src/test/resources/application.properties"));
        same("skips java", false, rule.checks("src/main/java/Application.java"));
    }

    private static void cookieHttpOnlyOff() {
        Rule rule = new CookieHttpOnlyOffRule();
        String file = "src/main/resources/application.properties";
        finds("http-only off", rule, file,
                "server.servlet.session.cookie.http-only=false", 1);
        finds("http-only off in nested yaml", rule, "application.yml",
                "server:\n  servlet:\n    session:\n      cookie:\n        http-only: false", 5);
        finds("http-only off on one yaml line", rule, "application-prod.yaml",
                "server.servlet.session.cookie.http-only: \"false\" # todo", 1);
        findsNothing("http-only on", rule, file,
                "server.servlet.session.cookie.http-only=true");
        findsNothing("secure off is a different setting", rule, file,
                "server.servlet.session.cookie.secure=false");
        findsNothing("http-only on in yaml", rule, "application.yml",
                "        http-only: true");
        findsNothing("commented http-only off", rule, file,
                "# server.servlet.session.cookie.http-only=false");
        same("cookie checks yaml", true, rule.checks("src/main/resources/application.yaml"));
        same("cookie skips test settings", false, rule.checks("src/test/resources/application.properties"));
        same("cookie skips java", false, rule.checks("src/main/java/Application.java"));
    }

    private static void debugLogging() {
        Rule rule = new DebugLoggingRule();
        String file = "src/main/resources/application.properties";
        finds("root debug", rule, file, "logging.level.root=DEBUG", 1);
        finds("root trace lower case", rule, file, "logging.level.root=trace", 1);
        finds("root debug with spaces", rule, file, "logging.level.root = Debug", 1);
        findsNothing("root info", rule, file, "logging.level.root=INFO");
        findsNothing("package debug", rule, file, "logging.level.com.example=DEBUG");
        findsNothing("commented root debug", rule, file, "# logging.level.root=DEBUG");
        same("checks properties", true, rule.checks(file));
        same("skips yaml", false, rule.checks("src/main/resources/application.yml"));
        same("skips test settings", false, rule.checks("src/test/resources/application.properties"));
    }

    private static void unlimitedUpload() {
        Rule rule = new UnlimitedUploadRule();
        String file = "src/main/resources/application.properties";
        String yaml = "src/main/resources/application.yml";
        finds("unlimited file size", rule, file, "spring.servlet.multipart.max-file-size=-1", 1);
        finds("unlimited request size with spaces", rule, file, "spring.servlet.multipart.max-request-size = -1", 1);
        findsNothing("file size limit", rule, file, "spring.servlet.multipart.max-file-size=10MB");
        findsNothing("request size limit", rule, file, "spring.servlet.multipart.max-request-size=20MB");
        findsNothing("commented unlimited", rule, file, "# spring.servlet.multipart.max-file-size=-1");
        finds("nested unlimited file size in yaml", rule, yaml,
                "spring:\n  servlet:\n    multipart:\n      max-file-size: -1", 4);
        finds("nested unlimited request size in quoted yaml", rule, yaml,
                "spring:\n  servlet:\n    multipart:\n      max-request-size: \"-1\" # todo", 4);
        finds("short form in yaml", rule, "src/main/resources/application-prod.yaml",
                "spring.servlet.multipart.max-file-size: -1", 1);
        findsNothing("finite nested yaml file size", rule, yaml,
                "spring:\n  servlet:\n    multipart:\n      max-file-size: 10MB");
        findsNothing("unrelated nested max-file-size", rule, yaml,
                "storage:\n  max-file-size: -1");
        findsNothing("shallower storage key after multipart", rule, yaml,
                "spring:\n  servlet:\n    multipart:\n      max-file-size: 10MB\nstorage:\n  max-file-size: -1");
        findsNothing("commented yaml unlimited", rule, yaml,
                "spring:\n  servlet:\n    multipart:\n#     max-file-size: -1");
        same("checks properties", true, rule.checks(file));
        same("checks yaml", true, rule.checks("src/main/resources/application.yaml"));
        same("skips test settings", false, rule.checks("src/test/resources/application.properties"));
        same("skips test yaml", false, rule.checks("src/test/resources/application.yml"));
    }

    private static void eagerCollection() {
        Rule rule = new EagerCollectionRule();
        String file = "src/main/java/Order.java";
        finds("eager one to many", rule, file,
                "@OneToMany(mappedBy = \"order\", fetch = FetchType.EAGER)\nprivate List<Item> items;", 1);
        finds("eager many to many", rule, file,
                "@ManyToMany(fetch = FetchType.EAGER)\nprivate Set<Tag> tags;", 1);
        finds("eager on the next line", rule, file,
                "@OneToMany(mappedBy = \"order\",\n        fetch = FetchType.EAGER)\nprivate List<Item> items;", 1);
        finds("eager with a static import", rule, file,
                "@ManyToMany(fetch = EAGER)\nprivate Set<Tag> tags;", 1);
        findsNothing("default fetch", rule, file,
                "@OneToMany(mappedBy = \"order\")\nprivate List<Item> items;");
        findsNothing("eager many to one", rule, file,
                "@ManyToOne(fetch = FetchType.EAGER)\nprivate Customer customer;");
        findsNothing("lazy collection", rule, file,
                "@OneToMany(mappedBy = \"order\", fetch = FetchType.LAZY)\nprivate List<Item> items;");
        findsNothing("commented annotation", rule, file,
                "// @OneToMany(fetch = FetchType.EAGER)");
        findsNothing("annotation in a string", rule, file,
                "String note = \"@OneToMany(fetch = FetchType.EAGER)\";");
        same("checks java", true, rule.checks(file));
        same("skips test files", false, rule.checks("src/test/java/OrderTest.java"));
    }

    private static void objectMapperInMethod() {
        Rule rule = new ObjectMapperInMethodRule();
        String file = "src/main/java/OrderService.java";
        finds("new mapper in method", rule, file,
                "public Order read(String json) throws Exception {\n        return new ObjectMapper().readValue(json, Order.class);\n    }", 2);
        finds("local variable in method", rule, file,
                "    void save() {\n        ObjectMapper mapper = new ObjectMapper();\n    }", 2);
        findsNothing("static final field", rule, file,
                "    private static final ObjectMapper MAPPER = new ObjectMapper();");
        findsNothing("instance field", rule, file,
                "    private final ObjectMapper mapper = new ObjectMapper();");
        findsNothing("injected bean", rule, file,
                "    public OrderService(ObjectMapper mapper) {\n        this.mapper = mapper;\n    }");
        findsNothing("bean method", rule, file,
                "    @Bean\n    public ObjectMapper objectMapper() {\n        ObjectMapper mapper = new ObjectMapper();\n        return mapper;\n    }");
        findsNothing("bean method with another annotation", rule, file,
                "    @Bean\n    @Primary\n    ObjectMapper objectMapper() {\n        if (pretty) {\n            return new ObjectMapper();\n        }\n    }");
        findsNothing("constructor", rule, file,
                "    public OrderService(OrderRepository orders) {\n        this.orders = orders;\n        this.mapper = new ObjectMapper();\n    }");
        finds("method after a bean method", rule, file,
                "    @Bean\n    Clock clock() {\n        return Clock.systemUTC();\n    }\n\n    Order read(String json) {\n        return new ObjectMapper().readValue(json, Order.class);\n    }", 7);
        finds("in a try block", rule, file,
                "    public Order read(String json) {\n        try {\n            return new ObjectMapper().readValue(json, Order.class);\n        } catch (IOException e) {\n        }\n    }", 3);
        findsNothing("comment", rule, file, "        // new ObjectMapper() would be slow here");
        findsNothing("string", rule, file, "        String note = \"new ObjectMapper()\";");
        same("checks java", true, rule.checks(file));
        same("skips test files", false, rule.checks("src/test/java/OrderServiceTest.java"));
    }

    private static void listRules() {
        List<String> names = Main.listRules();

        List<String> registeredNames = Rules.all().stream()
                .map(Rule::name)
                .toList();

        same("rule names are sorted",
                names.stream().sorted().toList(), names);

        same("all registered rules are listed",
                true, names.containsAll(registeredNames));

        same("one entry per registered rule",
                registeredNames.size(), names.size());
    }
    
    private static void dataOnEntity() {
        Rule rule = new DataOnEntityRule();
        String file = "src/main/java/Order.java";
        finds("data on entity", rule, file, "@Data\n@Entity\npublic class Order {", 1);
        finds("data after entity", rule, file, "@Entity\n@Data\npublic class Order {", 2);
        findsNothing("getter and setter on entity", rule, file, "@Getter\n@Setter\n@Entity\npublic class Order {");
        findsNothing("data without entity", rule, file, "@Data\npublic class OrderDto {");
        same("skips test files", false, rule.checks("src/test/java/Order.java"));
    }

    private static void staticDateFormat() {
        Rule rule = new StaticDateFormatRule();
        String file = "src/main/java/DateUtils.java";
        finds("private static final SimpleDateFormat", rule, file,
                "private static final SimpleDateFormat FORMAT = new SimpleDateFormat(\"yyyy-MM-dd\");", 1);
        finds("static DateFormat", rule, file,
                "static DateFormat format = new SimpleDateFormat(\"dd/MM\");", 1);
        finds("final static order", rule, file,
                "private final static SimpleDateFormat FORMAT = new SimpleDateFormat(\"yyyy-MM-dd\");", 1);
        finds("fully qualified type", rule, file,
                "public static final java.text.SimpleDateFormat FORMAT = new java.text.SimpleDateFormat(\"yyyy-MM-dd\");", 1);
        findsNothing("instance field", rule, file,
                "private final SimpleDateFormat format = new SimpleDateFormat(\"yyyy-MM-dd\");");
        findsNothing("DateTimeFormatter", rule, file,
                "private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern(\"yyyy-MM-dd\");");
        findsNothing("ThreadLocal wrapper", rule, file,
                "private static final ThreadLocal<SimpleDateFormat> FORMAT = new ThreadLocal<>();");
        findsNothing("static factory method", rule, file,
                "static SimpleDateFormat newFormat() { return new SimpleDateFormat(\"yyyy-MM-dd\"); }");
        findsNothing("comment", rule, file,
                "// private static final SimpleDateFormat FORMAT = new SimpleDateFormat(\"yyyy-MM-dd\");");
        findsNothing("string", rule, file,
                "String note = \"static SimpleDateFormat format = null;\";");
        same("suggests DateTimeFormatter", true,
                rule.run(file, List.of("static SimpleDateFormat format = new SimpleDateFormat(\"yyyy-MM-dd\");"))
                        .get(0).message().contains("DateTimeFormatter"));
        same("checks java", true, rule.checks(file));
        same("skips test files", false, rule.checks("src/test/java/DateUtilsTest.java"));
    }

    private static void threadSleep() {
        Rule rule = new ThreadSleepRule();
        String serviceFile = "src/main/java/OrderService.java";
        String controllerFile = "src/main/java/OrderController.java";
        finds("Thread.sleep call", rule, serviceFile, "Thread.sleep(1000);", 1);
        finds("TimeUnit.SECONDS.sleep call", rule, controllerFile, "TimeUnit.SECONDS.sleep(2);", 1);
        finds("TimeUnit.MILLISECONDS.sleep call", rule, serviceFile, "TimeUnit.MILLISECONDS.sleep(500);", 1);
        finds("Thread.sleep with space before paren", rule, serviceFile, "Thread.sleep (100);", 1);
        finds("qualified TimeUnit sleep call", rule, serviceFile,
                "java.util.concurrent.TimeUnit.MINUTES.sleep(1);", 1);
        finds("sleep after string containing comment marker", rule, serviceFile,
                "String a = \"x // y\"; Thread.sleep(1000);", 1);
        finds("sleep after quote char", rule, serviceFile, "if (c == '\"') Thread.sleep(1000);", 1);
        finds("sleep after inline block comment", rule, serviceFile, "/* note */ Thread.sleep(1000);", 1);
        finds("sleep after block comment marker in string", rule, serviceFile,
                "String a = \"/*\";\nThread.sleep(1000);", 2);
        finds("sleep after multi-line block comment closes", rule, serviceFile,
                "/*\nnote\n*/ Thread.sleep(1000);", 3);
        findsNothing("single-line comment", rule, serviceFile, "// Thread.sleep(1000);");
        findsNothing("comment after code", rule, serviceFile, "log.info(\"waiting\"); // TimeUnit.SECONDS.sleep(2);");
        findsNothing("block comment without stars", rule, serviceFile, "/*\nThread.sleep(1000);\n*/");
        findsNothing("block comment with stars", rule, serviceFile, "/*\n * Thread.sleep(1000);\n */");
        findsNothing("text in string", rule, serviceFile, "String msg = \"Thread.sleep(1000);\";");
        findsNothing("unrelated service sleep method", rule, serviceFile, "myService.sleep(1000);");
        findsNothing("unqualified sleep method", rule, serviceFile, "sleep(1000);");
        findsNothing("custom Thread class", rule, serviceFile, "MyThread.sleep(1000);");
        findsNothing("chained Thread name", rule, serviceFile, "foo.Thread.sleep(1000);");
        findsNothing("different method name", rule, serviceFile, "Thread.sleepHelper(1000);");
        findsNothing("non-TimeUnit enum variant", rule, serviceFile, "TimeUnit.CUSTOM.sleep(1);");
        same("checks service java files", true, rule.checks(serviceFile));
        same("checks controller java files", true, rule.checks(controllerFile));
        same("skips test java files", false, rule.checks("src/test/java/OrderServiceTest.java"));
        same("skips properties files", false, rule.checks("src/main/resources/application.properties"));
    }

    private static void cachedThreadPool() {
        Rule rule = new CachedThreadPoolRule();
        String file = "src/main/java/PoolConfig.java";
        finds("cached pool", rule, file,
                "ExecutorService pool = Executors.newCachedThreadPool();", 1);
        finds("cached pool with factory", rule, file,
                "return Executors.newCachedThreadPool(factory);", 1);
        finds("qualified cached pool", rule, file,
                "java.util.concurrent.Executors.newCachedThreadPool();", 1);
        finds("cached pool with whitespace", rule, file,
                "Executors . newCachedThreadPool (factory);", 1);
        findsNothing("fixed pool", rule, file, "Executors.newFixedThreadPool(10);");
        findsNothing("commented cached pool", rule, file, "// Executors.newCachedThreadPool();");
        findsNothing("block commented cached pool", rule, file,
                "/*\nExecutors.newCachedThreadPool();\n*/");
        finds("cached pool after block comment", rule, file,
                "/*\nnote\n*/ Executors.newCachedThreadPool();", 3);
        findsNothing("cached pool in string", rule, file,
                "String sample = \"Executors.newCachedThreadPool();\";");
        findsNothing("different class", rule, file, "MyExecutors.newCachedThreadPool();");
        findsNothing("different method", rule, file, "Executors.newCachedThreadPoolHelper();");
        same("checks application java", true, rule.checks(file));
        same("skips test java", false, rule.checks("src/test/java/PoolConfigTest.java"));
        same("skips properties", false, rule.checks("src/main/resources/application.properties"));
    }

    private static void permitAllPaths() {
        Rule rule = new PermitAllPathsRule();
        String file = "src/main/java/SecurityConfig.java";
        finds("requestMatchers permitAll", rule, file,
                ".requestMatchers(\"/**\").permitAll()", 1);
        finds("antMatchers permitAll", rule, file,
                ".antMatchers(\"/**\").permitAll()", 1);
        finds("spaces in the chain", rule, file,
                ".requestMatchers( \"/**\" ) .permitAll ()", 1);
        finds("permitAll on the next line", rule, file,
                ".requestMatchers(\"/**\")\n        .permitAll()", 1);
        findsNothing("public paths only", rule, file,
                ".requestMatchers(\"/public/**\").permitAll()");
        findsNothing("every path authenticated", rule, file,
                ".requestMatchers(\"/**\").authenticated()");
        findsNothing("comment", rule, file,
                "// .requestMatchers(\"/**\").permitAll()");
        findsNothing("comment after code", rule, file,
                ".requestMatchers(\"/**\").authenticated(); // was .permitAll()");
        same("checks java", true, rule.checks(file));
        same("skips test files", false, rule.checks("src/test/java/SecurityConfigTest.java"));
    }

    private static void openActuator() {
        Rule rule = new OpenActuatorRule();
        String file = "src/main/resources/application.properties";
        finds("wildcard exposure", rule, file, "management.endpoints.web.exposure.include=*", 1);
        finds("wildcard exposure with whitespace", rule, file, "management.endpoints.web.exposure.include = *", 1);
        finds("wildcard exposure after comma", rule, file, "management.endpoints.web.exposure.include=health,*", 1);
        finds("wildcard exposure after comma with space", rule, file, "management.endpoints.web.exposure.include=health, *", 1);
        finds("wildcard exposure before comma", rule, file, "management.endpoints.web.exposure.include=*,health", 1);
        finds("wildcard exposure at end of list", rule, file, "management.endpoints.web.exposure.include=health,info,*", 1);
        finds("wildcard exposure with trailing comment", rule, file, "management.endpoints.web.exposure.include=health, * # exposed", 1);
        finds("case-insensitive property key", rule, file, "MANAGEMENT.ENDPOINTS.WEB.EXPOSURE.INCLUDE = *", 1);
        findsNothing("restricted endpoint list", rule, file, "management.endpoints.web.exposure.include=health,info");
        findsNothing("hyphenated endpoint name", rule, file, "management.endpoints.web.exposure.include=health-check");
        findsNothing("wildcard only inside trailing comment", rule, file, "management.endpoints.web.exposure.include=health,info # *");
        findsNothing("commented-out wildcard", rule, file, "# management.endpoints.web.exposure.include=*");
        findsNothing("exclamation commented-out wildcard", rule, file, "! management.endpoints.web.exposure.include=*");
        findsNothing("exclude wildcard", rule, file, "management.endpoints.web.exposure.exclude=*");
        findsNothing("unrelated property key", rule, file, "app.endpoints.web.exposure.include=*");
        findsNothing("partial wildcard token", rule, file, "management.endpoints.web.exposure.include=health,foo*");
        same("checks application properties", true, rule.checks(file));
        same("checks profile-specific properties", true, rule.checks("src/main/resources/application-prod.properties"));
        same("checks bootstrap properties", true, rule.checks("src/main/resources/bootstrap.properties"));
        same("checks profile-specific bootstrap properties", true, rule.checks("src/main/resources/bootstrap-dev.properties"));
        same("skips yml files", false, rule.checks("src/main/resources/application.yml"));
        same("skips yaml files", false, rule.checks("src/main/resources/application.yaml"));
        same("skips test config files", false, rule.checks("src/test/resources/application.properties"));
        same("skips java files", false, rule.checks("src/main/java/Application.java"));
    }

    private static void weakHash() {
        Rule rule = new WeakHashRule();
        String file = "src/main/java/HashUtils.java";
        finds("MD5", rule, file, "MessageDigest.getInstance(\"MD5\");", 1);
        finds("SHA-1", rule, file, "MessageDigest.getInstance(\"SHA-1\");", 1);
        finds("lowercase sha1", rule, file, "MessageDigest.getInstance(\"sha1\");", 1);
        finds("MD5 with provider", rule, file, "MessageDigest.getInstance(\"md5\", \"SUN\");", 1);
        finds("fully qualified", rule, file, "java.security.MessageDigest.getInstance(\"Sha-1\");", 1);
        findsNothing("SHA-256", rule, file, "MessageDigest.getInstance(\"SHA-256\");");
        findsNothing("SHA-512", rule, file, "MessageDigest.getInstance(\"SHA-512\");");
        findsNothing("line comment", rule, file, "// MessageDigest.getInstance(\"MD5\");");
        findsNothing("block comment", rule, file, "/* MessageDigest.getInstance(\"SHA-1\"); */");
        findsNothing("string literal", rule, file, "String note = \"MessageDigest.getInstance(\\\"MD5\\\");\";");
        same("checks java", true, rule.checks(file));
        same("skips test files", false, rule.checks("src/test/java/HashUtilsTest.java"));
    }

    private static void insecureRandom() {
        Rule rule = new InsecureRandomRule();
        String file = "src/main/java/TokenService.java";
        finds("otp from Random", rule, file,
                "String otp = String.valueOf(new Random().nextInt(999999));", 1);
        finds("token random field", rule, file,
                "Random tokenRandom = new Random();", 1);
        finds("password with seed", rule, file,
                "String password = String.valueOf(new Random(seed).nextLong());", 1);
        finds("secret uppercase", rule, file,
                "var SECRET_RANDOM = new Random();", 1);
        findsNothing("SecureRandom", rule, file,
                "SecureRandom tokenRandom = new SecureRandom();");
        findsNothing("dice roll", rule, file,
                "int dice = new Random().nextInt(6);");
        findsNothing("keyword in comment", rule, file,
                "int dice = new Random().nextInt(6); // not a token");
        findsNothing("keyword in string", rule, file,
                "String label = \"token\"; int dice = new Random().nextInt(6);");
        same("checks java", true, rule.checks(file));
        same("skips test files", false, rule.checks("src/test/java/TokenServiceTest.java"));
    }

    private static void tlsChecksOff() {
        Rule rule = new TlsChecksOffRule();
        String file = "src/main/java/HttpClientConfig.java";
        finds("insecure trust manager", rule, file,
                "SslContextBuilder.forClient().trustManager(InsecureTrustManagerFactory.INSTANCE);", 1);
        finds("noop hostname verifier", rule, file,
                "builder.setSSLHostnameVerifier(NoopHostnameVerifier.INSTANCE);", 1);
        finds("trust all strategy", rule, file,
                "builder.loadTrustMaterial(null, TrustAllStrategy.INSTANCE);", 1);
        finds("fully qualified", rule, file,
                "var verifier = org.apache.hc.client5.http.ssl.NoopHostnameVerifier.INSTANCE;", 1);
        findsNothing("import line", rule, file,
                "import io.netty.handler.ssl.util.InsecureTrustManagerFactory;");
        findsNothing("line comment", rule, file,
                "// trustManager(InsecureTrustManagerFactory.INSTANCE) for local testing");
        findsNothing("block comment", rule, file,
                "/* NoopHostnameVerifier.INSTANCE */");
        findsNothing("string literal", rule, file,
                "String note = \"TrustAllStrategy.INSTANCE\";");
        same("checks java", true, rule.checks(file));
        same("skips test files", false, rule.checks("src/test/java/HttpClientConfigTest.java"));
    }

    private static void insecureSessionCookie() {
        Rule rule = new InsecureSessionCookieRule();
        String file = "src/main/resources/application.properties";
        finds("session cookie not secure", rule, file,
                "server.servlet.session.cookie.secure=false", 1);
        finds("spaces and uppercase FALSE", rule, file,
                "server.servlet.session.cookie.secure = FALSE", 1);
        finds("colon separator with trailing comment", rule, file,
                "server.servlet.session.cookie.secure: false # local only", 1);
        findsNothing("session cookie secure", rule, file,
                "server.servlet.session.cookie.secure=true");
        findsNothing("commented out", rule, file,
                "# server.servlet.session.cookie.secure=false");
        findsNothing("other cookie setting", rule, file,
                "server.servlet.session.cookie.http-only=false");
        findsNothing("not a boolean false", rule, file,
                "server.servlet.session.cookie.secure=falsex");
        same("checks application.properties", true, rule.checks(file));
        same("checks application-prod.properties", true,
                rule.checks("src/main/resources/application-prod.properties"));
        same("checks bootstrap.properties", true, rule.checks("bootstrap.properties"));
        same("skips yaml for now", false, rule.checks("src/main/resources/application.yml"));
        same("skips test settings", false,
                rule.checks("src/test/resources/application.properties"));
        same("skips unrelated configuration", false, rule.checks("other.properties"));
    }

    private static void errorMessage() {
        Rule rule = new ErrorMessageRule();
        String file = "src/main/resources/application.properties";
        finds("always", rule, file, "server.error.include-message=always", 1);
        finds("spaces and uppercase ALWAYS", rule, file, "server.error.include-message = ALWAYS", 1);
        finds("colon separator with trailing comment", rule, file, "server.error.include-message: always # temp", 1);
        findsNothing("never", rule, file, "server.error.include-message=never");
        findsNothing("on_param", rule, file, "server.error.include-message=on_param");
        findsNothing("commented out", rule, file, "# server.error.include-message=always");
        same("checks application.properties", true, rule.checks(file));
        same("checks application-prod.properties", true, rule.checks("src/main/resources/application-prod.properties"));
        same("checks yaml", true, rule.checks("src/main/resources/application.yml"));
        finds("spring boot 4 name", rule, file, "spring.web.error.include-message=always", 1);
        findsNothing("spring boot 4 name never", rule, file, "spring.web.error.include-message=never");
        finds("spring boot 4 name on one yaml line", rule, "application.yml", "spring.web.error.include-message: always", 1);
        finds("nested yaml", rule, "application.yml", "spring:\n  web:\n    error:\n      include-message: always", 4);
        same("skips test settings", false, rule.checks("src/test/resources/application.properties"));
    }

    private static void staticValue() {
        Rule rule = new StaticValueRule();
        String file = "src/main/java/AppConfig.java";
        finds("annotation on previous line", rule, file,
                "@Value(\"${app.name}\")\nprivate static String name;", 1);
        finds("annotation on same line", rule, file,
                "@Value(\"${app.port}\") private static int port;", 1);
        finds("annotation with another annotation in between", rule, file,
                "@Value(\"${app.name}\")\n@Deprecated\nprivate static String name;", 1);
        finds("static field with default initializer", rule, file,
                "@Value(\"${app.port:8080}\")\nprivate static int port = 8080;", 1);
        finds("final static order", rule, file,
                "@Value(\"${app.name}\")\nprivate final static String name;", 1);
        findsNothing("instance field", rule, file,
                "@Value(\"${app.name}\")\nprivate String name;");
        findsNothing("static constant without Value", rule, file,
                "private static final String NAME = \"app\";");
        findsNothing("commented annotation", rule, file,
                "// @Value(\"${app.name}\") private static String name;");
        findsNothing("static method", rule, file,
                "@Value(\"${app.name}\")\npublic static void setName(String name) {}");
        same("checks java", true, rule.checks(file));
        same("skips test files", false, rule.checks("src/test/java/AppConfigTest.java"));
    }

    private static void missingFolder() throws IOException {
        Path folder = Files.createTempDirectory("spring-check");
        Path missing = folder.resolve("missing");
        same("missing folder", "spring-check: " + missing + " does not exist", Main.validatePath(missing));
        same("existing folder", true, Main.validatePath(folder) == null);
        Files.delete(folder);
    }

    private static void autowiredStatic() {
        Rule rule = new AutowiredStaticRule();
        String file = "src/main/java/Service.java";
        same("static autowiring rule name", "autowired-static", rule.name());
        finds("static field below Autowired", rule, file, "@Autowired\nprivate static UserService userService;", 2);
        finds("static field next to Autowired", rule, file, "@Autowired private static Clock clock;", 1);
        finds("optional injection with qualifier", rule, file,
                "@Autowired(required = false)\n@Qualifier(\"main\")\nprivate static Map<String, User> users;", 3);
        finds("other annotation on the same line", rule, file, "@Deprecated @Autowired static final Clock clock = null;", 1);
        finds("comment after annotation", rule, file,
                "@Autowired /* required */\nprivate static Clock clock;", 2);
        finds("qualified annotation with spaces", rule, file,
                "@org.springframework.beans.factory.annotation.Autowired (required = false) static Clock clock;", 1);
        finds("initializer on the next line", rule, file,
                "@Autowired\nprivate static Clock clock =\n    Clock.systemUTC();", 2);
        finds("comment marker in a literal", rule, file,
                "String marker = \"/*\";\n@Autowired private static Clock clock;", 2);
        findsNothing("instance field", rule, file, "@Autowired\nprivate UserService userService;");
        findsNothing("static logger without Autowired", rule, file,
                "private static final Logger log = LoggerFactory.getLogger(X.class);");
        findsNothing("annotation belongs to the first field", rule, file,
                "@Autowired private Clock clock;\nprivate static Clock other;");
        findsNothing("static setter", rule, file, "@Autowired\npublic static void setClock(Clock clock) {}");
        findsNothing("similarly named annotation", rule, file, "@AutowiredExtra private static Clock clock;");
        findsNothing("commented field", rule, file, "/*\n@Autowired\nprivate static Clock clock;\n*/");
        findsNothing("comment starts after code", rule, file,
                "int x; /*\n@Autowired private static Clock clock;\n*/");
        findsNothing("field name containing static", rule, file, "@Autowired private Clock staticClock;");
        same("checks production Java", true, rule.checks(file));
        same("skips test Java", false, rule.checks("src/test/java/ServiceTest.java"));
        same("skips non-Java files", false, rule.checks("src/main/resources/application.properties"));
    }

    private static void readmeListsEveryRule() throws IOException {
        List<String> tableRules = Files.readAllLines(Path.of("README.md")).stream()
                .filter(line -> line.startsWith("| `") || line.startsWith("| [`"))
                .map(line -> line.split("`")[1])
                .toList();
        List<String> ruleNames = Rules.all().stream()
                .map(Rule::name)
                .toList();

        same("README lists every rule", true, tableRules.containsAll(ruleNames));
        same("README names no unknown rule", true, ruleNames.containsAll(tableRules));
        same("README has one row per rule", ruleNames.size(), tableRules.size());
    }

    private static void secretInLog() {
        Rule rule = new SecretInLogRule();
        String file = "src/main/java/LoginService.java";
        finds("password argument", rule, file,
                "log.info(\"Login for {} with password {}\", user, password);", 1);
        finds("token concatenated", rule, file, "logger.debug(\"token=\" + token);", 1);
        finds("secret variable", rule, file, "log.warn(\"key {}\", secretKey);", 1);
        finds("getter", rule, file, "LOG.error(\"bad login {}\", user.getPassword());", 1);
        findsNothing("no secret argument", rule, file, "log.info(\"Login for {}\", user);");
        findsNothing("secret id", rule, file, "log.trace(\"Executing deleteSecret [{}]\", secretId);");
        findsNothing("name of a token cookie", rule, file,
                "log.debug(\"created cookie '{}'\", accessTokenCookie.getName());");
        findsNothing("token counter", rule, file,
                "log.info(\"Total tokens spent: {}\", totalTokenCounter.get());");
        finds("plain token", rule, file, "log.info(\"token {}\", token);", 1);
        finds("token getter", rule, file, "log.info(\"Access token: {}\", request.getAccessToken());", 1);
        finds("name and value", rule, file, "log.debug(\"{}={}\", token.getName(), token.getValue());", 1);
        findsNothing("word only in the message", rule, file,
                "log.warn(\"Password reset requested for {}\", user);");
        findsNothing("comment", rule, file, "// log.info(\"password {}\", password);");
        findsNothing("not a log call", rule, file, "audit.record(password);");
        same("skips test java files", false, rule.checks("src/test/java/LoginServiceTest.java"));
        same("checks service files", true, rule.checks(file));
    }
  
    private static void headersDisabled() {
        Rule rule = new HeadersDisabledRule();
        String file = "src/main/java/SecurityConfig.java";
        same("headers disabled rule name", "headers-disabled", rule.name());
        finds("headers disabled chained", rule, file, "http.headers().disable();", 1);
        finds("headers disabled lambda", rule, file, "http.headers(headers -> headers.disable());", 1);
        finds("headers disabled method reference", rule, file, "http.headers(AbstractHttpConfigurer::disable);", 1);
        findsNothing("headers frame options configured", rule, file,
                "http.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));");
        findsNothing("frame options disabled lambda", rule, file,
                "http.headers(headers -> headers.frameOptions(frame -> frame.disable()));");
        findsNothing("frame options disabled chained", rule, file,
                "http.headers().frameOptions().disable();");
        findsNothing("commented out", rule, file, "// http.headers().disable();");
        findsNothing("in a string", rule, file, "String s = \"http.headers().disable();\";");
        same("checks production java", true, rule.checks(file));
        same("skips test files", false, rule.checks("src/test/java/SecurityConfigTest.java"));
       }
    private static void csrfDisabled() {
        Rule rule = new CsrfDisabledRule();
        String file = "src/main/java/SecurityConfig.java";
        finds("csrf().disable()", rule, file, "http.csrf().disable();", 1);
        finds("lambda disable", rule, file, "http.csrf(csrf -> csrf.disable());", 1);
        finds("method reference disable", rule, file,
                "http.csrf(AbstractHttpConfigurer::disable);", 1);
        findsNothing("withDefaults", rule, file, "http.csrf(Customizer.withDefaults());");
        findsNothing("comment", rule, file, "// http.csrf().disable();");
        findsNothing("in a string", rule, file, "String s = \"http.csrf().disable()\";");
        same("skips test java files", false, rule.checks("src/test/java/SecurityConfigTest.java"));
        same("checks main java files", true, rule.checks(file));
    }

    private static void readOnlyWrite() {
    Rule rule = new ReadOnlyWriteRule();
    String file = "src/main/java/OrderService.java";

    finds("read-only save", rule, file,
            "@Transactional(readOnly = true)\npublic void saveOrder() {}", 1);

    finds("read-only update", rule, file,
            "@Transactional(readOnly = true)\npublic void updateOrder() {}", 1);

    finds("read-only delete", rule, file,
            "@Transactional(readOnly = true)\npublic void deleteOrder() {}", 1);

    finds("read-only create", rule, file,
            "@Transactional(readOnly = true)\npublic void createOrder() {}", 1);

    finds("read-only insert", rule, file,
            "@Transactional(readOnly = true)\npublic void insertOrder() {}", 1);

    finds("read-only remove", rule, file,
            "@Transactional(readOnly = true)\npublic void removeOrder() {}", 1);

    finds("same line annotation", rule, file,
            "@Transactional(readOnly=true) public void saveOrder() {}", 1);

    finds("additional annotation arguments", rule, file,
            "@Transactional(timeout = 10, readOnly = true)\npublic void saveOrder() {}", 1);

    finds("additional annotation", rule, file,
            "@Transactional(readOnly = true)\n@Override\npublic void saveOrder() {}", 1);

    findsNothing("read-only find", rule, file,
            "@Transactional(readOnly = true)\npublic Order findOrder() {}");

    findsNothing("normal transaction", rule, file,
            "@Transactional\npublic void saveOrder() {}");

    findsNothing("read-only false", rule, file,
            "@Transactional(readOnly = false)\npublic void saveOrder() {}");

    findsNothing("without annotation", rule, file,
            "public void saveOrder() {}");

    findsNothing("write word not at beginning", rule, file,
            "@Transactional(readOnly = true)\npublic void findAndSave() {}");

    findsNothing("commented annotation", rule, file,
            "// @Transactional(readOnly = true)\npublic void saveOrder() {}");
}

    private static void optionalField() {
        Rule rule = new OptionalFieldRule();
        String file = "src/main/java/User.java";
        finds("optional field", rule, file, "private Optional<String> nickname;", 1);
        finds("optional field with value", rule, file,
                "private static final Optional<String> EMPTY = Optional.empty();", 1);
        finds("optional parameter", rule, file,
                "public void update(Optional<String> nickname) { }", 1);
        finds("parameter among others", rule, file,
                "void update(long id, Optional<Map<String, Integer>> tags, int n) { }", 1);
        finds("parameter on its own line", rule, file, "void update(long id,\n        Optional<String> nickname,\n        int n) { }", 2);
        findsNothing("optional return type", rule, file, "public Optional<User> findUser(long id) { return null; }");
        findsNothing("plain field", rule, file, "private String nickname;");
        findsNothing("local variable", rule, file, "Optional<User> user = repository.find(id);");
        findsNothing("final local variable", rule, file, "final Optional<User> user = repository.find(id);");
        findsNothing("private optional return type", rule, file, "private Optional<User> find(long id) { return null; }");
        findsNothing("comment", rule, file, "// private Optional<String> nickname;");
        same("skips test java files", false, rule.checks("src/test/java/UserTest.java"));
        same("checks main java files", true, rule.checks(file));
    }

    private static void queryWithoutModifying() {
        Rule rule = new QueryWithoutModifyingRule();
        String file = "src/main/java/UserRepository.java";
        String jpaImport = "import org.springframework.data.jpa.repository.Query;\n";

        finds("delete query without modifying", rule, file,
                jpaImport + "@Query(\"delete from User u where u.active = false\")\nint deleteInactive();", 2);
        finds("update query without modifying", rule, file,
                jpaImport + "@Query(\"UPDATE User u SET u.active = false\")\nint deactivate();", 2);
        finds("insert native query without modifying", rule, file,
                jpaImport + "@Query(value = \"insert into audit_log(msg) values (:msg)\", nativeQuery = true)\nvoid log(String msg);", 2);
        finds("query on next line", rule, file,
                jpaImport + "@Query(\n    \"delete from User u where u.active = false\"\n)\nint deleteInactive();", 2);
        finds("text block query", rule, file,
                jpaImport + "@Query(\"\"\"\n    DELETE FROM User u\n    WHERE u.active = false\n    \"\"\")\nint deleteInactive();", 2);
        finds("concatenated query string", rule, file,
                jpaImport + "@Query(\"delete from User u \" + \"where u.active = false\")\nint deleteInactive();", 2);
        finds("update setting field named value", rule, file,
                jpaImport + "@Query(\"update Setting s set s.value = :v\")\nint updateValue(String v);", 2);
        finds("modifying on previous method before same-line semicolon", rule, file,
                jpaImport + "@Modifying @Query(\"delete from A a\")\nint first(); @Query(\"delete from B b\")\nint second();", 3);

        findsNothing("modifying above query", rule, file,
                jpaImport + "@Modifying\n@Query(\"delete from User u where u.active = false\")\nint deleteInactive();");
        findsNothing("modifying below query", rule, file,
                jpaImport + "@Query(\"delete from User u where u.active = false\")\n@Modifying\nint deleteInactive();");
        findsNothing("modifying with options", rule, file,
                jpaImport + "@Modifying(clearAutomatically = true)\n@Query(\"update User u set u.active = false\")\nint deactivate();");
        findsNothing("select query", rule, file,
                jpaImport + "@Query(\"select u from User u where u.active = true\")\nList<User> findActive();");
        findsNothing("select with updatedAt field", rule, file,
                jpaImport + "@Query(\"select u.updatedAt from User u\")\nList<Instant> findDates();");
        findsNothing("native delete with RETURNING", rule, file,
                jpaImport + "@Query(value = \"DELETE FROM tokens WHERE id = :id RETURNING *\", nativeQuery = true)\nToken deleteAndReturn(Long id);");
        findsNothing("non-JPA R2DBC repository", rule, file,
                "import org.springframework.data.r2dbc.repository.Query;\n@Query(\"delete from users\")\nMono<Void> deleteAll();");
        findsNothing("commented out query", rule, file,
                jpaImport + "// @Query(\"delete from User u\")\nint deleteInactive();");
        same("skips test java files", false, rule.checks("src/test/java/UserRepositoryTest.java"));
        same("checks main java files", true, rule.checks(file));
    }

    private static void plainHttpUrl() {
        Rule rule = new PlainHttpUrlRule();
        String file = "src/main/java/PaymentService.java";
        // External HTTP URLs
        finds("external payment URL", rule, file, "String url = \"http://payments.example.com/api\";", 1);
        finds("external partner URL", rule, file, "String url = \"http://api.partner.io/v1\";", 1);
        // HTTPS should not be detected
        findsNothing("HTTPS URL", rule, file, "String url = \"https://payments.example.com/api\";");
        // Local addresses should not be detected
        findsNothing("localhost", rule, file, "String url = \"http://localhost:8080\";");
        findsNothing("loopback", rule, file, "String url = \"http://127.0.0.1:9000\";");
        findsNothing("zero address", rule, file, "String url = \"http://0.0.0.0\";");
        // Comments should not be detected
        findsNothing("single line comment", rule, file, "// String url = \"http://old.example.com\";");
        findsNothing("block comment", rule, file, "/* String url = \"http://old.example.com\"; */");
        // XML namespaces and schemas should not be detected
        findsNothing("W3C schema", rule, file, "String schema = \"http://www.w3.org/2001/XMLSchema\";");
        findsNothing("XML SAX feature", rule, file, "String feature = \"http://xml.org/sax/features/external-general-entities\";");
        findsNothing("SOAP schema", rule, file, "String schema = \"http://schemas.xmlsoap.org/example\";");
        // File selection
        same("checks Java files", true, rule.checks("src/main/java/PaymentService.java"));
        same("skips non-Java files", false, rule.checks("src/main/resources/application.properties"));
        same("skips test files", false, rule.checks("src/test/java/PaymentServiceTest.java"));
        same("multiple URLs in one string", 2, rule.run(file, List.of("String urls = \"http://one.example.com http://two.example.com\";")).size());
        finds("URL in Java text block", rule, file, "String url = \"\"\"\nhttp://payments.example.com\n\"\"\";", 2);
        findsNothing("multiline block comment", rule, file, "/*\nhttp://old.example.com\n*/");
        findsNothing("XML namespace with uppercase host", rule, file, "String schema = \"http://WWW.W3.ORG/2001/XMLSchema\";");
        // Dynamic hosts should be ignored
        findsNothing("formatted host", rule, file, "String url = String.format(\"http://%s:%d\", host, port);");
        findsNothing("variable host", rule, file, "String url = \"http://${host}/api\";");
        // IPv6 loopback and local service names should be ignored
        findsNothing("IPv6 loopback", rule, file, "String url = \"http://[::1]:8080\";");
        findsNothing("local service name", rule, file, "String url = \"http://user-service/api\";");
        // Names that look like a URL are never requested
        findsNothing("Xerces feature", rule, file, "factory.setFeature(\"http://apache.org/xml/features/disallow-doctype-decl\", true);");
        findsNothing("namespace that ends with a hash", rule, file, "String ns = \"http://spdx.org/rdf/terms#\";");
        findsNothing("namespace path", rule, file, "uris.put(\"dbchangelog\", \"http://www.liquibase.org/xml/ns/dbchangelog\");");
        findsNothing("DTD", rule, file, "setOutputProperty(DOCTYPE_SYSTEM, \"http://example.org/dwr20.dtd\");");
        findsNothing("schemas host", rule, file, "String ns = \"http://schemas.openxmlformats.org/package/2006\";");
        findsNothing("URL inside a text", rule, file, "String license = \"obtain one at http://mozilla.org/MPL/2.0/.\";");
        findsNothing("example for the API docs", rule, file, "@Schema(description = \"Package url\", example = \"http://example.org/fw/1\")");
        finds("URL after an example", rule, file, "@Schema(example = \"http://example.org\")\nString url = \"http://api.partner.io\";", 2);
        finds("path that only starts like a name", rule, file, "String url = \"http://api.partner.io/xmlexport\";", 1);
    }

    private static void weakBcrypt() {
        Rule rule = new WeakBcryptRule();
        String file = "src/main/java/SecurityConfig.java";
        same("weak bcrypt rule name", "weak-bcrypt", rule.name());
        finds("strength 4", rule, file, "new BCryptPasswordEncoder(4);", 1);
        finds("version and strength 8", rule, file, "new BCryptPasswordEncoder(BCryptVersion.$2B, 8);", 1);
        finds("strength 9", rule, file, "new BCryptPasswordEncoder(9);", 1);
        findsNothing("default constructor", rule, file, "new BCryptPasswordEncoder();");
        findsNothing("strength 10", rule, file, "new BCryptPasswordEncoder(10);");
        findsNothing("strength 12", rule, file, "new BCryptPasswordEncoder(12);");
        findsNothing("variable strength", rule, file, "new BCryptPasswordEncoder(strength);");
        findsNothing("default sentinel -1", rule, file, "new BCryptPasswordEncoder(-1);");
        findsNothing("commented out", rule, file, "// new BCryptPasswordEncoder(4);");
        findsNothing("in a string", rule, file, "String s = \"new BCryptPasswordEncoder(4);\";");
        same("checks production java", true, rule.checks(file));
        same("skips test files", false, rule.checks("src/test/java/SecurityConfigTest.java"));
    }

    private static void postConstructTransactional() {
        Rule rule = new PostConstructTransactionalRule();
        String file = "src/main/java/StartupLoader.java";
        same("post-construct-transactional rule name", "post-construct-transactional", rule.name());
        finds("PostConstruct then Transactional", rule, file,
                "@PostConstruct\n@Transactional\npublic void loadDefaults() {", 2);
        finds("Transactional then PostConstruct", rule, file,
                "@Transactional\n@PostConstruct\npublic void loadDefaults() {", 1);
        finds("other annotation between them", rule, file,
                "@PostConstruct\n@SuppressWarnings(\"unused\")\n@Transactional(readOnly = true)\npublic void loadDefaults() {", 3);
        finds("annotations on same line", rule, file,
                "@PostConstruct @Transactional public void loadDefaults() {", 1);
        finds("multiline Transactional options", rule, file,
                "@Transactional(\n    readOnly = true\n)\n@PostConstruct\npublic void loadDefaults() {", 1);
        finds("fully qualified annotations", rule, file,
                "@jakarta.annotation.PostConstruct\n@org.springframework.transaction.annotation.Transactional\npublic void loadDefaults() {", 2);
        finds("comment between annotations", rule, file,
                "@PostConstruct\n// run inside a transaction\n@Transactional\npublic void loadDefaults() {", 3);
        findsNothing("PostConstruct only", rule, file,
                "@PostConstruct\npublic void loadDefaults() {");
        findsNothing("Transactional only", rule, file,
                "@Transactional\npublic void save() {");
        findsNothing("EventListener with Transactional", rule, file,
                "@EventListener(ApplicationReadyEvent.class)\n@Transactional\npublic void loadDefaults() {");
        findsNothing("separate methods", rule, file,
                "@PostConstruct\npublic void loadDefaults() {\n}\n\n@Transactional\npublic void save() {\n}");
        findsNothing("commented out Transactional", rule, file,
                "@PostConstruct\n// @Transactional\npublic void loadDefaults() {");
        findsNothing("block commented out PostConstruct", rule, file,
                "/*\n@PostConstruct\n*/\n@Transactional\npublic void loadDefaults() {");
        findsNothing("different annotation prefix", rule, file,
                "@PostConstruct\n@TransactionalEventListener\npublic void loadDefaults() {");
        findsNothing("annotations inside string literal", rule, file,
                "String s = \"@PostConstruct @Transactional\";");
        findsNothing("annotations inside text block", rule, file,
                "String documentation = \"\"\"\n    @PostConstruct\n    @Transactional\n    public void example() {}\n    \"\"\";");
        finds("real annotations after text block", rule, file,
                "String documentation = \"\"\"\n    @PostConstruct\n    @Transactional\n    public void example() {}\n    \"\"\";\n@PostConstruct\n@Transactional\npublic void realInit() {", 7);
        findsNothing("escaped closing quotes inside text block", rule, file,
                "String documentation = \"\"\"\n    \\\"\\\"\\\"\n    @PostConstruct\n    @Transactional\n    public void example() {}\n    \"\"\";");
        finds("comment opener inside text block does not hide real bug", rule, file,
                "String example = \"\"\"\n    /* not a comment\n    \"\"\";\n@PostConstruct\n@Transactional\npublic void realInit() {", 5);
        findsNothing("trailing comment mentioning Transactional", rule, file,
                "@PostConstruct // not @Transactional\npublic void loadDefaults() {");
        findsNothing("class-level Transactional with PostConstruct method", rule, file,
                "@Transactional\npublic class StartupLoader {\n    @PostConstruct\n    public void loadDefaults() {\n    }\n}");
        same("reports only once per method", 1,
                rule.run(file, List.of("@PostConstruct", "@Transactional", "public void loadDefaults() {")).size());
        same("checks production java", true, rule.checks(file));
        same("skips test files", false, rule.checks("src/test/java/StartupLoaderTest.java"));
        same("skips non-java files", false, rule.checks("src/main/resources/application.properties"));
    }

}

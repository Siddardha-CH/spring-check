# Changelog

All notable changes to Spring Check are listed here. The project uses [semantic versioning](https://semver.org/); before 1.0, a minor version can add rules that find new problems in code that passed before.

## [Unreleased]

### Added

- `frame-options-disabled`: frame options turned off, so another site can frame your pages (#201 by @kekee0724).

## [0.5.0] - 2026-12-29

### Added

- `optional-field`: `Optional` used as a field or a method parameter (#144 by @rajumuke-dev).
- `final-transactional`: `@Transactional` on a `final` method, which Spring ignores (#145 by @gautam-parmar-ai).
- `readonly-write`: a method with `@Transactional(readOnly = true)` that seems to write (#151 by @Anas-Sd).
- `enable-web-mvc`: `@EnableWebMvc`, which turns off the MVC settings of Spring Boot (#166 by @THEclaudi1).
- `insecure-random`: `java.util.Random` used for a token, OTP or password (#113, #178 by @kekee0724).
- `tls-checks-off`: TLS certificate checks turned off with `InsecureTrustManagerFactory`, `NoopHostnameVerifier` or `TrustAllStrategy` (#155, #177 by @kekee0724).
- `insecure-session-cookie`: `server.servlet.session.cookie.secure=false` in a `.properties` file (#112, #195 by @kekee0724).
- `cookie-http-only-off`: `server.servlet.session.cookie.http-only=false` (#194 by @sarthakshetty94).
- `headers-disabled`: the default security headers of Spring Security turned off (#130 by @satya1211-gif).
- `weak-bcrypt`: `BCryptPasswordEncoder` with a strength below 10 (#163 by @satya1211-gif).
- `plain-http-url`: an `http://` address of another host in Java code (#180 by @iambalmukund).
- `query-without-modifying`: a `@Query` that runs `UPDATE`, `DELETE` or `INSERT` without `@Modifying` (#181 by @jayesh-pandharkar).
- `cacheable-void`: `@Cacheable` on a `void` method (#193 by @Althafhussainvpz).
- `cached-thread-pool`: `Executors.newCachedThreadPool()`, which has no upper limit (#189 by @chiragdhunna).
- `format-in-log`: `String.format(...)` inside a log call (#190 by @akshansh578-AK).
- `bean-overriding`: `spring.main.allow-bean-definition-overriding=true` (#192 by @Hecoder1).
- `circular-references`: `spring.main.allow-circular-references=true` (#171 by @THEclaudi1).
- `profile-in-profile-file`: `spring.profiles.active` in a profile file, which stops Spring Boot from starting (#173 by @shivam6392).
- `--changed-since <ref>`, and the `changed-since` input of the Action, check only the files that changed (#179 by @TanishqPratapSingh01).
- `error-message` and `error-stacktrace` also know the `spring.web.error` names of Spring Boot 4 (#174 by @AnushkJain2201).
- `unlimited-upload` also reads YAML files (#170 by @maxlongartist).

### Fixed

- `secret-in-log` no longer reports names, ids, types and counts of a secret, such as `secretId`, `accessTokenCookie.getName()` or `totalTokenCounter`. A line that also logs the value is still reported.
- The SARIF output test no longer uses a filename with a double quote on Windows, where such a path cannot be constructed, so the test suite runs there.
- `transactional-self-call` no longer reports a call made from inside another `@Transactional` method, where it already runs in that transaction, unless the called method asks for `REQUIRES_NEW`, `NESTED` or `NOT_SUPPORTED`.
- `missing-valid` no longer reports `String`, `byte[]`, `JsonNode`, `ObjectNode` and `Map` bodies, where `@Valid` has nothing to check (#148 by @iambalmukund).

## [0.4.1] - 2026-12-27

### Fixed

- A very long string in a `.java` file, such as an image as text, stopped the whole check with a `StackOverflowError`.
- `optional-primitive-param` no longer reports a primitive `boolean`, because Spring uses `false` when it is missing.
- `object-mapper-in-method` no longer reports `@Bean` methods and constructors, which create the mapper only once.
- `open-cors` no longer reports `allowedHeaders = "*"` next to a named origin, an origin from a property, or `@CrossOrigin` in a string. It now also reads an annotation split over several lines.

## [0.4.0] - 2026-12-27

### Added

- `system-exit`: `System.exit(...)` in application code, which stops the whole JVM (#120 by @kekee0724).
- `private-cacheable`: `@Cacheable`, `@CachePut` or `@CacheEvict` on a private method, which Spring ignores (#109, #121 by @kekee0724).
- `weak-hash`: `MessageDigest` with `MD5` or `SHA-1` (#81, #95 by @pavan20004).
- `error-message`: `server.error.include-message=always` (#84, #96 by @pavan20004).
- `static-value`: `@Value` on a `static` field, which Spring does not set (#23, #97 by @pavan20004).
- `unlimited-upload`: an upload size limit of `-1` (#88, #89 by @rajumuke-dev).
- `secret-in-log`: a password, secret or token variable passed to a log call (#71, #78 by @kekee0724).
- `open-cors`: `@CrossOrigin` that allows every site (#2, #77 by @adsblack).
- `autowired-static`: `@Autowired` on a `static` field, which Spring does not set (#107, #128 by @haloerkay).
- `swagger-in-prod`: Swagger UI turned on in the production profile (#127, #129 by @rajumuke-dev).
- `optional-primitive-param`: `@RequestParam(required = false)` on a primitive type (#110, #131 by @Sushil211).
- `health-details`: `management.endpoint.health.show-details=always` (#39, #132 by @mrinosuke).
- `csrf-disabled`: CSRF protection turned off (#22, #133 by @mrinosuke).
- `spring-check:ignore-file` in one of the first ten lines skips the whole file (#37, #135 by @Navinkumar2001).

### Fixed

- A folder that does not exist now gives a clear message and exit code 2 instead of a stack trace (#27, #134 by @MohammadaminAlbooyeh). In the GitHub Action, a wrong path fails the step even with `fail-on-problems: false`.

## [0.3.0] - 2026-12-26

### Added

- `print-stack-trace`: `e.printStackTrace()`, which skips the logger (#1, #54 by @HEMANTHSWAMY26).
- `plain-text-passwords`: `NoOpPasswordEncoder`, which stores passwords in plain text (#48, #52 by @UpstateAllstarz).
- `sql-concatenation`: SQL built by adding a value to a string in the first argument of a query call (#61, #63 by @thecodeworm).
- `transactional-self-call`: a `@Transactional` method called from inside its own class, which skips the proxy (#35, #67 by @thecodeworm).
- `h2-console`: `spring.h2.console.enabled=true` or `web-allow-others=true` (#58, #68 by @rz7mong).
- `eager-collection`: `FetchType.EAGER` on a `@OneToMany` or `@ManyToMany` collection (#47, #69 by @Diqzhk).
- `--format json` and `--format sarif`, for scripts and GitHub code scanning (#50, #64, #32, #65 by @thecodeworm).
- A `.spring-check` file in the checked folder turns rules off for that project (#34, #66 by @thecodeworm).
- The GitHub Action takes `fail-on-problems: false` to report problems without failing the step (#29, #56 by @wooyun240623-svg).
- `docs/rules.md` explains each rule with a before and after (#57 by @z500-dev).
- A test checks that the README lists every rule (#30, #55 by @yyych159321).
- `exception-without-cause`: an exception rethrown with only the message, which loses the original stack trace (#70, #73 by @Navinkumar2001).
- `actuator-show-values`: actuator settings that show secret values in plain text (#59, #74 by @igniteprosperety-collab).
- `object-mapper-in-method`: `new ObjectMapper()` inside a method instead of a shared instance (#75 by @kekee0724).
- `open-in-view`: `spring.jpa.open-in-view` left on, which holds a database connection for the whole request (#76 by @mrinosuke).
- `database-without-ssl`: a database URL that turns SSL off (#79 by @huuhau2797-ai).
- `debug-logging`: root logging at `DEBUG` or `TRACE` (#26, #80 by @dobarabusarar-doe).
- `data-on-entity`: Lombok `@Data` on an `@Entity` (#86, #90 by @rajumuke-dev).
- `catch-throwable`: `catch (Throwable t)` (#87, #91 by @rajumuke-dev).
- `show-sql`: `spring.jpa.show-sql=true` (#92 by @HPS03).
- `static-date-format`: a `static` `SimpleDateFormat`, which is not thread-safe (#82, #93 by @pavan20004).
- `thread-sleep`: `Thread.sleep` blocking a thread (#83, #99 by @vedant4375).
- `permit-all-paths`: `permitAll()` on `"/**"` (#98 by @rzk-raw).
- `open-actuator`: `management.endpoints.web.exposure.include=*` (#5, #108 by @jayswalhimanshu74-cmd).
- `--version` prints the version (#62, #94 by @haseemajaz).

## [0.2.0] - 2026-12-24

### Added

- `private-async`: `@Async` on a private method, which Spring ignores (#38, #42 by @mathadmkr).
- `missing-valid`: `@RequestBody` without `@Valid` or `@Validated` (#7, #18 by @JulianAscenzi).
- `request-mapping-any-method`: `@RequestMapping` on a method without `method`, which accepts every HTTP method (#24, #44 by @aaditya755).
- `open-requests`: `.anyRequest().permitAll()` leaving unmatched endpoints open (#12, #19 by @JulianAscenzi).
- `error-stacktrace`: `server.error.include-stacktrace=always` in properties or YAML (#25, #45 by @aaditya755).
- `spring-check:ignore` in a comment skips a line (#10, #20 by @JulianAscenzi).
- `--list-rules` prints every rule in alphabetical order without scanning (#28, #41 by @PiyushNile1509).
- The output shows the number of problems for each rule before the total (#21 by @almiyp).

### Fixed

- `system-out` now finds a print anywhere on a line, not only at the start, and ignores prints inside strings and comments (#8, #43 by @aaditya755).

## [0.1.0] - 2026-12-22

First release, with the `hardcoded-secret`, `field-injection`, `private-transactional`, `system-out` and `empty-catch` rules, and a GitHub Action.

[Unreleased]: https://github.com/Siddardha-CH/spring-check/compare/v0.5.0...HEAD
[0.5.0]: https://github.com/Siddardha-CH/spring-check/compare/v0.4.1...v0.5.0
[0.4.1]: https://github.com/Siddardha-CH/spring-check/compare/v0.4.0...v0.4.1
[0.4.0]: https://github.com/Siddardha-CH/spring-check/compare/v0.3.0...v0.4.0
[0.3.0]: https://github.com/Siddardha-CH/spring-check/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/Siddardha-CH/spring-check/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/Siddardha-CH/spring-check/releases/tag/v0.1.0

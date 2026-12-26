# Changelog

All notable changes to Spring Check are listed here. The project uses [semantic versioning](https://semver.org/); before 1.0, a minor version can add rules that find new problems in code that passed before.

## [Unreleased]

## [0.3.0] - 2026-12-26

### Added

- `secret-in-log`: a password, secret or token variable passed to a log call (#71).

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

[0.2.0]: https://github.com/Siddardha-CH/spring-check/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/Siddardha-CH/spring-check/releases/tag/v0.1.0

# Contributing

Thanks for helping. You don't need open source experience. You need Git and Java 17 or later.

## Steps

1. Pick an [open issue](https://github.com/Siddardha-CH/spring-check/issues) and comment that you want to work on it. If someone has already claimed it, pick another.
2. Fork this repo, then clone your fork and make a branch:

```bash
git clone https://github.com/YOUR-USERNAME/spring-check.git
cd spring-check
git switch -c my-change
```

3. Make your change and add tests for it.
4. Run the tests:

```bash
javac -d out src/springcheck/*.java test/springcheck/*.java
java -cp out springcheck.Tests
```

5. Commit, push, and open a pull request. Write `Closes #` and the issue number in the description.

## Adding a rule

1. Copy `src/springcheck/SystemOutRule.java` and rename it.
2. Change three methods:
   - `name()` is the short name shown in the output.
   - `checks(file)` says which files to read.
   - `run(file, lines)` returns the problems found.
3. Add your rule to the list in `Rules.java`.
4. Add tests in `test/springcheck/Tests.java`. Include code that should be found and code that should not.
5. Add a row to the table in `README.md`.

## What makes a good pull request

- It does one thing.
- The tests pass.
- You can explain every line. Using AI tools is fine, but say so in the description.

Stuck? Ask on the issue. No question is too small.

When you cut a release, update the `VERSION` constant in `src/springcheck/Main.java` to the new release version.

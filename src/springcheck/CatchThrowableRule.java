package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class CatchThrowableRule implements Rule {
    private static final Pattern CATCH_THROWABLE = Pattern.compile(
            "^(?:\\}\\s*)?catch\\s*\\(\\s*(?:final\\s+)?(?:java\\.lang\\.)?Throwable\\s+\\w+\\s*\\)");

    @Override
    public String name() {
        return "catch-throwable";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (CATCH_THROWABLE.matcher(lines.get(i).trim()).find()) {
                problems.add(new Problem(
                        file,
                        i + 1,
                        name(),
                        "Catching Throwable also catches OutOfMemoryError and StackOverflowError."));
            }
        }
        return problems;
    }
}

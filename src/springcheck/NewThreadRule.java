package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class NewThreadRule implements Rule {
    private static final Pattern NEW_THREAD = Pattern.compile("\\bnew\\s+Thread\\s*\\(");
    // Characters are matched too, so that '"' does not look like the start of a string.
    private static final Pattern TEXT = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*+\"|'(?:\\\\.|[^'\\\\])++'");
    private static final Pattern COMMENT = Pattern.compile("//.*|/\\*.*?(?:\\*/|$)");

    @Override
    public String name() {
        return "new-thread";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String code = code(lines.get(i));
            // A shutdown hook needs a Thread, so that one is fine.
            if (!code.contains("addShutdownHook") && NEW_THREAD.matcher(code).find()) {
                problems.add(new Problem(file, i + 1, name(),
                        "new Thread(...) has no upper limit and does not take part in the shutdown of Spring. "
                                + "Use @Async or a ThreadPoolTaskExecutor instead."));
            }
        }
        return problems;
    }

    /** The line without strings and comments. */
    private static String code(String line) {
        if (line.trim().startsWith("*")) {
            return ""; // inside a block comment
        }
        String withoutText = TEXT.matcher(line).replaceAll("\"\"");
        return COMMENT.matcher(withoutText).replaceAll("");
    }
}

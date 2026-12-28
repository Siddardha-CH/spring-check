package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class CachedThreadPoolRule implements Rule {
    private static final Pattern CACHED = Pattern.compile("\\bExecutors\\.newCachedThreadPool\\s*\\(");
    // Characters are matched too, so that '"' does not look like the start of a string.
    private static final Pattern TEXT = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*+\"|'(?:\\\\.|[^'\\\\])++'");
    private static final Pattern COMMENT = Pattern.compile("//.*|/\\*.*?(?:\\*/|$)");

    @Override
    public String name() {
        return "cached-thread-pool";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (CACHED.matcher(code(lines.get(i))).find()) {
                problems.add(new Problem(file, i + 1, name(),
                        "Executors.newCachedThreadPool() has no upper limit on threads and can run out of memory under load. Use a bounded pool, such as newFixedThreadPool or a ThreadPoolTaskExecutor with a max size."));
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

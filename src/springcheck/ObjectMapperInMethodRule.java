package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class ObjectMapperInMethodRule implements Rule {
    private static final Pattern NEW_MAPPER = Pattern.compile("\\bnew\\s+ObjectMapper\\s*\\(");
    // A field is created once, so it is fine: a modifier before the type, or a
    // package-private field declaration at class level (four spaces or less).
    private static final Pattern FIELD = Pattern.compile(
            "^\\s*(?:private|protected|public|static|final)\\b[^=;]*\\bObjectMapper\\s+\\w+\\s*="
                    + "|^ {0,4}ObjectMapper\\s+\\w+\\s*=");
    private static final Pattern TEXT = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])+'");
    private static final Pattern COMMENT = Pattern.compile("//.*|/\\*.*?(?:\\*/|$)");

    @Override
    public String name() {
        return "object-mapper-in-method";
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
            if (NEW_MAPPER.matcher(code).find() && !FIELD.matcher(code).find()) {
                problems.add(new Problem(file, i + 1, name(),
                        "This creates a new ObjectMapper on every call and ignores the one Spring Boot "
                                + "configures. Inject the ObjectMapper bean instead."));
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

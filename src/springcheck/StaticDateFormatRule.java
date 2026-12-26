package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class StaticDateFormatRule implements Rule {
    private static final Pattern STATIC_DATE_FORMAT = Pattern.compile(
            "\\bstatic\\s+(?:(?:public|private|protected|final|volatile|transient)\\s+)*"
                    + "(?:java\\.text\\.)?(?:SimpleDateFormat|DateFormat)\\s+\\w+\\s*[=;]");
    // Characters are matched too, so that '"' does not look like the start of a string.
    private static final Pattern TEXT = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])+'");
    private static final Pattern COMMENT = Pattern.compile("//.*|/\\*.*?(?:\\*/|$)");

    @Override
    public String name() {
        return "static-date-format";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (STATIC_DATE_FORMAT.matcher(code(lines.get(i))).find()) {
                problems.add(new Problem(file, i + 1, name(),
                        "SimpleDateFormat and DateFormat are not thread-safe. Avoid static fields and use DateTimeFormatter instead."));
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

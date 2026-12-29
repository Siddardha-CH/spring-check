package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class JacksonDefaultTypingRule implements Rule {
    private static final Pattern ENABLE = Pattern.compile("\\benableDefaultTyping\\s*\\(");
    private static final Pattern ACTIVATE = Pattern.compile("\\bactivateDefaultTyping\\s*\\(");
    private static final Pattern LAISSEZ_FAIRE = Pattern.compile("\\bLaissezFaireSubTypeValidator\\b");
    // Characters are matched too, so that '"' does not look like the start of a string.
    private static final Pattern TEXT = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*+\"|'(?:\\\\.|[^'\\\\])++'");
    private static final Pattern COMMENT = Pattern.compile("//.*|/\\*.*?(?:\\*/|$)");

    @Override
    public String name() {
        return "jackson-default-typing";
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
            boolean unsafe = ENABLE.matcher(code).find()
                    || (ACTIVATE.matcher(code).find() && LAISSEZ_FAIRE.matcher(code).find());
            if (unsafe) {
                problems.add(new Problem(file, i + 1, name(),
                        "Jackson default typing lets the JSON choose which class is created, so outside JSON can run code. "
                                + "Use activateDefaultTyping with a BasicPolymorphicTypeValidator, or @JsonTypeInfo on the classes that need it."));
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

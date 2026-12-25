package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class EagerCollectionRule implements Rule {
    private static final Pattern COLLECTION = Pattern.compile("@(?:OneToMany|ManyToMany)\\b");
    private static final Pattern EAGER = Pattern.compile("\\bfetch\\s*=\\s*(?:FetchType\\s*\\.\\s*)?EAGER\\b");
    // Characters are matched too, so that '"' does not look like the start of a string.
    private static final Pattern TEXT = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])+'");
    private static final Pattern COMMENT = Pattern.compile("//.*|/\\*.*?(?:\\*/|$)");

    @Override
    public String name() {
        return "eager-collection";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            Matcher annotation = COLLECTION.matcher(code(lines.get(i)));
            if (annotation.find() && EAGER.matcher(options(lines, i, annotation.end())).find()) {
                problems.add(new Problem(file, i + 1, name(),
                        "This collection is fetched eagerly, so it is loaded every time the entity is read. "
                                + "Use FetchType.LAZY and load it only where you need it."));
            }
        }
        return problems;
    }

    /** The annotation's options, which may continue over the next lines. */
    private static String options(List<String> lines, int start, int from) {
        StringBuilder text = new StringBuilder(code(lines.get(start)).substring(from).trim());
        if (!text.toString().startsWith("(")) {
            return "";
        }
        int depth = 0;
        for (int i = start; i < lines.size(); i++) {
            String line = i == start ? text.toString() : code(lines.get(i));
            if (i > start) {
                text.append('\n').append(line);
            }
            for (char c : line.toCharArray()) {
                if (c == '(') {
                    depth++;
                } else if (c == ')' && --depth == 0) {
                    return text.toString();
                }
            }
        }
        return text.toString();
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

package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class MoneyAsDoubleRule implements Rule {
    private static final Pattern MONEY_FIELD = Pattern.compile(
            "^\\s*(?:@[\\w.]+(?:\\([^)]*\\))?\\s+)*"
                    + "(?:(?:private|protected|public|static|final|transient|volatile)\\s+)+"
                    + "(?:double|float|Double|Float)\\s+(\\w+)\\s*[;=]");
    private static final Pattern MONEY_NAME = Pattern.compile(
            "price|amount|balance|salary|cost", Pattern.CASE_INSENSITIVE);
    // Characters are matched too, so that '"' does not look like the start of a string.
    private static final Pattern TEXT = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*+\"|'(?:\\\\.|[^'\\\\])++'");
    private static final Pattern COMMENT = Pattern.compile("//.*|/\\*.*?(?:\\*/|$)");

    @Override
    public String name() {
        return "money-as-double";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        boolean entity = false;
        for (String line : lines) {
            if (code(line).contains("@Entity")) {
                entity = true;
                break;
            }
        }
        if (!entity) {
            return problems;
        }
        for (int i = 0; i < lines.size(); i++) {
            java.util.regex.Matcher matcher = MONEY_FIELD.matcher(code(lines.get(i)));
            if (matcher.find() && MONEY_NAME.matcher(matcher.group(1)).find()) {
                problems.add(new Problem(file, i + 1, name(),
                        "double and float cannot hold most decimal amounts exactly, so money totals end up "
                                + "wrong by small amounts. Use BigDecimal for money instead."));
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

package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class WeakHashRule implements Rule {
    private static final Pattern WEAK_HASH = Pattern.compile(
            "\\bMessageDigest\\.getInstance\\s*\\(\\s*\"(?:MD5|SHA-?1)\"\\s*[,)]",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern STRING_OR_COMMENT = Pattern.compile(
            "(\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])+')|//.*|/\\*.*?(?:\\*/|$)");

    @Override
    public String name() {
        return "weak-hash";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (WEAK_HASH.matcher(withoutComments(lines.get(i))).find()) {
                problems.add(new Problem(file, i + 1, name(),
                        "MD5 and SHA-1 are broken hash algorithms. Use SHA-256 or stronger (or BCrypt/Argon2 for passwords)."));
            }
        }
        return problems;
    }

    /** The line with comments removed, keeping string literals intact. */
    private static String withoutComments(String line) {
        if (line.trim().startsWith("*")) {
            return ""; // inside a block comment
        }
        Matcher matcher = STRING_OR_COMMENT.matcher(line);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String literal = matcher.group(1);
            matcher.appendReplacement(result, Matcher.quoteReplacement(literal != null ? literal : ""));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}

package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class InsecureRandomRule implements Rule {
    private static final Pattern NEW_RANDOM = Pattern.compile("\\bnew\\s+Random\\s*\\(");
    private static final Pattern SECRET_WORD = Pattern.compile(
            "token|otp|password|secret", Pattern.CASE_INSENSITIVE);
    // Characters are matched too, so that '"' does not look like the start of a string.
    private static final Pattern TEXT = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*+\"|'(?:\\\\.|[^'\\\\])++'");
    private static final Pattern COMMENT = Pattern.compile("//.*|/\\*.*?(?:\\*/|$)");

    @Override
    public String name() {
        return "insecure-random";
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
            if (NEW_RANDOM.matcher(code).find() && SECRET_WORD.matcher(code).find()) {
                problems.add(new Problem(file, i + 1, name(),
                        "java.util.Random is predictable, so a token, OTP or password made with it can be guessed. Use java.security.SecureRandom instead."));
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

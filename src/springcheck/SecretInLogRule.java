package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SecretInLogRule implements Rule {
    private static final Pattern LOG_CALL = Pattern.compile(
            "\\b(?:log|logger|LOG|LOGGER)\\.(?:trace|debug|info|warn|error)\\s*\\(");
    // A variable (or getter) whose name says it holds a secret, e.g. password,
    // apiToken, secretKey or getPassword(). Strings are stripped first, so a
    // message that only mentions the word does not match.
    private static final Pattern SECRET = Pattern.compile(
            "(?i)\\b\\w*(?:password|secret|token)\\w*\\b");
    // Characters are matched too, so that '"' does not look like the start of a string.
    private static final Pattern TEXT = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*+\"|'(?:\\\\.|[^'\\\\])++'");
    private static final Pattern COMMENT = Pattern.compile("//.*|/\\*.*?(?:\\*/|$)");
    // Logging only the name or id of a secret is fine, e.g. token.getName().
    private static final Pattern NAME_OR_ID = Pattern.compile("^\\s*\\.\\s*get(?:Name|Id)\\s*\\(\\s*\\)");
    // Names that hold no secret value, e.g. secretId or totalTokenCounter.
    private static final String[] SAFE_SUFFIXES = {
            "Id", "Ids", "ID", "IDs", "Name", "Type", "Count", "Counter" };

    @Override
    public String name() {
        return "secret-in-log";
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
            if (LOG_CALL.matcher(code).find() && hasSecretToReport(code)) {
                problems.add(new Problem(file, i + 1, name(),
                        "This writes a password, secret or token to the log. "
                                + "Log files are read by more people than the code, so leave the value out."));
            }
        }
        return problems;
    }

    /** Whether a secret-like name on the line holds a value worth reporting. */
    private static boolean hasSecretToReport(String code) {
        Matcher matcher = SECRET.matcher(code);
        while (matcher.find()) {
            if (isSafeName(matcher.group())) {
                continue;
            }
            if (NAME_OR_ID.matcher(code.substring(matcher.end())).find()) {
                continue;
            }
            return true;
        }
        return false;
    }

    private static boolean isSafeName(String name) {
        for (String suffix : SAFE_SUFFIXES) {
            if (name.endsWith(suffix)) {
                return true;
            }
        }
        return false;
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

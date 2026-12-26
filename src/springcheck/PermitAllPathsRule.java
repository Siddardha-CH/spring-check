package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class PermitAllPathsRule implements Rule {
    // Only the exact "/**" pattern counts: it matches every path, so
    // permitAll() on it turns off login for the whole application.
    private static final Pattern MATCHER =
            Pattern.compile("\\b(?:requestMatchers|antMatchers)\\s*\\(\\s*\"/\\*\\*\"\\s*\\)");
    private static final Pattern PERMIT_ALL = Pattern.compile("^\\s*\\.permitAll\\s*\\(");
    private static final Pattern SAME_LINE =
            Pattern.compile("\\b(?:requestMatchers|antMatchers)\\s*\\(\\s*\"/\\*\\*\"\\s*\\)\\s*\\.permitAll\\s*\\(");

    @Override
    public String name() {
        return "permit-all-paths";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = withoutComment(lines.get(i));
            if (line.trim().startsWith("*")) {
                continue; // inside a block comment
            }
            boolean found = SAME_LINE.matcher(line).find();
            if (!found && MATCHER.matcher(line).find()) {
                // The chain may continue on the next line: .permitAll()
                for (int j = i + 1; j < lines.size(); j++) {
                    String next = withoutComment(lines.get(j));
                    if (next.isBlank()) {
                        continue;
                    }
                    found = PERMIT_ALL.matcher(next).find();
                    break;
                }
            }
            if (found) {
                problems.add(new Problem(file, i + 1, name(),
                        "permitAll() on \"/**\" lets everyone reach every endpoint without logging in. "
                                + "Require authentication, or narrow the pattern to the paths that are public."));
            }
        }
        return problems;
    }

    /** The line without a trailing // comment; string contents are kept. */
    private static String withoutComment(String line) {
        boolean inString = false;
        boolean inChar = false;
        for (int i = 0; i + 1 < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\\' && (inString || inChar)) {
                i++;
            } else if (c == '"' && !inChar) {
                inString = !inString;
            } else if (c == '\'' && !inString) {
                inChar = !inChar;
            } else if (!inString && !inChar && c == '/' && line.charAt(i + 1) == '/') {
                return line.substring(0, i);
            }
        }
        return line;
    }
}

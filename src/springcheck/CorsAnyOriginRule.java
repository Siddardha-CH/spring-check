package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class CorsAnyOriginRule implements Rule {
    private static final Pattern PROHIBITED_PATTERN = Pattern.compile("(?:allowedOrigins|addAllowedOrigin)\\(\\s*\"\\*\"\\s*\\)");
    private static final String MESSAGE = "You shouldn't use methods like this: allowedOrigins(\"*\") or addAllowedOrigin(\"*\") " +
                                            "in your code because it lets every website call the API from a browser. " +
                                            "Better to name the origin you trust, for example: addAllowedOrigin(\"https://example.com\")";

    @Override
    public String name() {
        return "cors-any-origin";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (PROHIBITED_PATTERN.matcher(code(lines.get(i))).find()) {
                problems.add(new Problem(file, i + 1, name(),
                        MESSAGE));
            }
        }
        return problems;
    }

    private static String code(String line) {
        String trimmedLine = line.trim();
        if (trimmedLine.startsWith("*") || trimmedLine.startsWith("//") || trimmedLine.startsWith("/*")) {
            return ""; // commented line
        }

        boolean inString = false;
        for (int i = 0; i < trimmedLine.length(); i++) {
            if (trimmedLine.charAt(i) == '"') {
                inString = !inString;
            } else if (!inString && trimmedLine.startsWith("//", i)) {
                return trimmedLine.substring(0, i);
            }
        }
        return trimmedLine;
    }
}

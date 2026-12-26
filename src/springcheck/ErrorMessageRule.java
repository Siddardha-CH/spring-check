package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class ErrorMessageRule implements Rule {
    private static final Pattern INCLUDE_MESSAGE_ALWAYS = Pattern.compile(
            "^\\s*server\\.error\\.include-message\\s*[=:]\\s*always\\s*(?:#.*)?$",
            Pattern.CASE_INSENSITIVE);

    @Override
    public String name() {
        return "error-message";
    }

    @Override
    public boolean checks(String file) {
        String name = file.substring(file.lastIndexOf('/') + 1);
        return name.startsWith("application") && name.endsWith(".properties") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (INCLUDE_MESSAGE_ALWAYS.matcher(lines.get(i)).matches()) {
                problems.add(new Problem(file, i + 1, name(),
                        "This sends the exception message to every client, which can leak internal details. Use never, or on_param while debugging."));
            }
        }
        return problems;
    }
}

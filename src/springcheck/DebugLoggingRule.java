package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class DebugLoggingRule implements Rule {
    private static final Pattern ROOT_DEBUG = Pattern.compile(
            "^\\s*logging\\.level\\.root\\s*[=:]\\s*(?:debug|trace)\\s*$",
            Pattern.CASE_INSENSITIVE);

    @Override
    public String name() {
        return "debug-logging";
    }

    @Override
    public boolean checks(String file) {
        String name = file.substring(file.lastIndexOf('/') + 1);
        boolean settings = name.startsWith("application") || name.startsWith("bootstrap");
        return settings && name.endsWith(".properties") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (ROOT_DEBUG.matcher(lines.get(i)).matches()) {
                problems.add(new Problem(file, i + 1, name(),
                        "Root logging is set to DEBUG or TRACE, which floods the logs and can print request bodies and tokens. Use INFO, and turn DEBUG on for one package only when you need it."));
            }
        }
        return problems;
    }
}

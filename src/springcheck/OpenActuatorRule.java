package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OpenActuatorRule implements Rule {
    private static final Pattern EXPOSE_INCLUDE = Pattern.compile(
            "^\\s*management\\.endpoints\\.web\\.exposure\\.include\\s*[=:]\\s*(.*)$",
            Pattern.CASE_INSENSITIVE);

    @Override
    public String name() {
        return "open-actuator";
    }

    @Override
    public boolean checks(String file) {
        String lower = file.replace('\\', '/').toLowerCase();
        String name = lower.substring(lower.lastIndexOf('/') + 1);
        boolean settings = name.startsWith("application") || name.startsWith("bootstrap");
        return settings && name.endsWith(".properties") && !lower.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (exposesAll(lines.get(i))) {
                problems.add(new Problem(file, i + 1, name(),
                        "All Actuator web endpoints are exposed, which can reveal internal application information. "
                                + "List only the endpoints you need, such as health,info."));
            }
        }
        return problems;
    }

    private static boolean exposesAll(String line) {
        Matcher matcher = EXPOSE_INCLUDE.matcher(line);
        if (!matcher.matches()) {
            return false;
        }
        String value = matcher.group(1);
        int comment = value.indexOf('#');
        if (comment >= 0) {
            value = value.substring(0, comment);
        }
        for (String endpoint : value.split(",")) {
            if ("*".equals(endpoint.trim())) {
                return true;
            }
        }
        return false;
    }
}

package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class ShowSqlRule implements Rule {
    private static final Pattern PROPERTY = Pattern.compile(
            "^\\s*spring\\.jpa\\.show-sql\\s*[=:]\\s*true\\s*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern YAML = Pattern.compile(
            "^\\s*(?:(?:spring\\.)?jpa\\.)?show-sql\\s*:\\s*([\"']?)true\\1\\s*(?:#.*)?$",
            Pattern.CASE_INSENSITIVE);

    @Override
    public String name() {
        return "show-sql";
    }

    @Override
    public boolean checks(String file) {
        String name = file.substring(file.lastIndexOf('/') + 1);
        boolean settings = name.startsWith("application") || name.startsWith("bootstrap");
        return settings && (name.endsWith(".properties") || isYaml(name)) && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        // Nested YAML may contain only the last part of the setting name.
        Pattern setting = isYaml(file) ? YAML : PROPERTY;
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (setting.matcher(lines.get(i)).matches()) {
                problems.add(new Problem(file, i + 1, name(),
                        "This prints SQL statements to the console. Disable show-sql outside debugging."));
            }
        }
        return problems;
    }

    private static boolean isYaml(String file) {
        return file.endsWith(".yml") || file.endsWith(".yaml");
    }
}

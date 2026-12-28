package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class ShutdownEndpointRule implements Rule {
    private static final Pattern SHUTDOWN_ON = Pattern.compile(
            "^\\s*management\\.endpoint\\.shutdown\\.(?:enabled\\s*[=:]\\s*true|access\\s*[=:]\\s*unrestricted)\\s*$",
            Pattern.CASE_INSENSITIVE);

    @Override
    public String name() {
        return "shutdown-endpoint";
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
            if (SHUTDOWN_ON.matcher(lines.get(i)).matches()) {
                problems.add(new Problem(file, i + 1, name(),
                        "The Actuator shutdown endpoint is turned on, so anyone who can reach it can stop the application with one HTTP request. Remove this setting."));
            }
        }
        return problems;
    }
}

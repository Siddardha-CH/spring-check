package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class H2ConsoleRule implements Rule {
    private static final Pattern ENABLED = setting("spring\\.h2\\.console\\.enabled");
    private static final Pattern WEB_ALLOW_OTHERS = setting("spring\\.h2\\.console\\.settings\\.web-allow-others");

    @Override
    public String name() {
        return "h2-console";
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
            if (ENABLED.matcher(lines.get(i)).matches()) {
                problems.add(new Problem(file, i + 1, name(),
                        "The H2 console is turned on, so anyone who finds /h2-console can run SQL on the database. Turn it off outside local development."));
            } else if (WEB_ALLOW_OTHERS.matcher(lines.get(i)).matches()) {
                problems.add(new Problem(file, i + 1, name(),
                        "The H2 console accepts connections from other machines, so anyone who can reach it can run SQL on the database. Turn web-allow-others off outside local development."));
            }
        }
        return problems;
    }

    private static Pattern setting(String name) {
        return Pattern.compile("^\\s*" + name + "\\s*[=:]\\s*true\\s*$", Pattern.CASE_INSENSITIVE);
    }
}

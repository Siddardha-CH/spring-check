package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class DevtoolsRemoteRule implements Rule {
    private static final Pattern PROPERTY = Pattern.compile(
            "^\\s*spring\\.devtools\\.remote\\.secret\\s*[=:]\\s*\\S.*$",
            Pattern.CASE_INSENSITIVE);

    @Override
    public String name() {
        return "devtools-remote";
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
            if (PROPERTY.matcher(lines.get(i)).matches()) {
                problems.add(new Problem(file, i + 1, name(),
                        "Remote DevTools is turned on, so anyone with the secret can push code into "
                                + "the running application. Remove the secret outside development."));
            }
        }
        return problems;
    }
}

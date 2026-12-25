package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class OpenCorsRule implements Rule {
    // @CrossOrigin with no arguments, or with "*" as an origin:
    // @CrossOrigin, @CrossOrigin("*"), @CrossOrigin(origins = "*"),
    // @CrossOrigin(origins = {"https://example.com", "*"})
    private static final Pattern ANNOTATION = Pattern.compile("@CrossOrigin\\b\\s*(\\(([^)]*)\\))?");
    private static final Pattern STAR_ORIGIN = Pattern.compile("\"\\*\"");
    private static final Pattern ORIGINS = Pattern.compile("\\b(?:origins|originPatterns|value)\\s*=");
    // A quoted URL names a trusted origin even without an argument name:
    // @CrossOrigin("https://example.com")
    private static final Pattern NAMED_ORIGIN = Pattern.compile("\"https?://[^\"]+\"");

    @Override
    public String name() {
        return "open-cors";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.startsWith("//") || line.startsWith("*")) {
                continue; // comment
            }
            var matcher = ANNOTATION.matcher(lines.get(i));
            if (!matcher.find()) {
                continue;
            }
            String arguments = matcher.group(2);
            boolean open = arguments == null
                    || arguments.isBlank()
                    || STAR_ORIGIN.matcher(arguments).find()
                    || (!ORIGINS.matcher(arguments).find()
                                                      && !NAMED_ORIGIN.matcher(arguments).find());
            if (open) {
                problems.add(new Problem(file, i + 1, name(),
                        "@CrossOrigin here lets any website call this API. "
                                + "Name the origins you trust, for example @CrossOrigin(origins = \"https://example.com\")."));
            }
        }
        return problems;
    }
}

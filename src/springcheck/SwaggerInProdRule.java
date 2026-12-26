package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class SwaggerInProdRule implements Rule {
    private static final Pattern ENABLED = Pattern.compile(
            "^\\s*springdoc\\.swagger-ui\\.enabled\\s*[=:]\\s*true\\s*$", Pattern.CASE_INSENSITIVE);

    @Override
    public String name() {
        return "swagger-in-prod";
    }

    @Override
    public boolean checks(String file) {
        String name = file.substring(file.lastIndexOf('/') + 1);
        return name.equals("application-prod.properties") || name.equals("application-production.properties");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (ENABLED.matcher(lines.get(i)).matches()) {
                problems.add(new Problem(file, i + 1, name(),
                        "Swagger UI is turned on in a production profile, so anyone can see every endpoint and try them. Turn it off in production."));
            }
        }
        return problems;
    }
}

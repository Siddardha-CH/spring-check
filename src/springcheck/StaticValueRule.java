package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class StaticValueRule implements Rule {
    private static final Pattern VALUE_ANNOTATION = Pattern.compile(
            "^@Value(?:\\([^)]*\\))?");
    private static final Pattern STATIC_FIELD = Pattern.compile(
            "^(?:@\\w+(?:\\([^)]*\\))?\\s+)*(?:(?:private|protected|public|final)\\s+)*static\\s+"
                    + "(?:(?:private|protected|public|final)\\s+)*[\\w.<>,?\\[\\]]+\\s+\\w+(?:\\s*=[^;]*)?\\s*;.*$");

    @Override
    public String name() {
        return "static-value";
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
            if (VALUE_ANNOTATION.matcher(line).find() && STATIC_FIELD.matcher(declaration(lines, i)).matches()) {
                problems.add(new Problem(file, i + 1, name(),
                        "Spring does not inject @Value into a static field, so it stays null or 0. Remove static (or use a setter if you need a static value)."));
            }
        }
        return problems;
    }

    private static String declaration(List<String> lines, int start) {
        String rest = VALUE_ANNOTATION.matcher(lines.get(start).trim()).replaceFirst("").trim();
        int next = start + 1;
        while (next < lines.size() && (rest.isEmpty() || rest.matches("@\\w+(?:\\([^)]*\\))?"))) {
            rest = lines.get(next).trim();
            next++;
        }
        return rest;
    }
}

package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class PrivateCacheableRule implements Rule {
    private static final Pattern ANNOTATION = Pattern.compile(
            "^@(Cacheable|CachePut|CacheEvict)(?:\\s*\\([^)]*\\))?(?:\\s+|$).*");
    private static final Pattern PRIVATE_METHOD = Pattern.compile(
            "^(?:@\\w+(?:\\([^)]*\\))?\\s+)*private\\s+(?:(?:static|final|synchronized)\\s+)*[\\w.<>,?\\[\\] ]+\\s+\\w+\\s*\\(.*$");

    @Override
    public String name() {
        return "private-cacheable";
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
            java.util.regex.Matcher annotation = ANNOTATION.matcher(line);
            if (annotation.matches()
                    && PRIVATE_METHOD.matcher(declaration(lines, i)).matches()) {
                problems.add(new Problem(file, i + 1, name(),
                        "@" + annotation.group(1) + " is on a private method, so Spring's cache proxy ignores it. "
                                + "Make the method public, or move it to another bean."));
            }
        }
        return problems;
    }

    private static String declaration(List<String> lines, int start) {
        String rest = lines.get(start).trim()
                .replaceFirst("^@(Cacheable|CachePut|CacheEvict)(?:\\s*\\([^)]*\\))?", "").trim();
        int next = start + 1;
        while (next < lines.size() && (rest.isEmpty() || rest.matches("@\\w+(?:\\([^)]*\\))?"))) {
            rest = lines.get(next).trim();
            next++;
        }
        return rest;
    }
}

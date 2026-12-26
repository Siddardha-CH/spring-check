package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AutowiredStaticRule implements Rule {
    private static final Pattern TEXT_OR_COMMENT = Pattern.compile(
            "\"(?:\\\\.|[^\"\\\\])*+\"|'(?:\\\\.|[^'\\\\])++'|//.*|/\\*.*?\\*/");
    private static final Pattern ANNOTATION = Pattern.compile("@([\\w.]+)\\s*(?:\\([^)]*\\)\\s*)?");
    private static final Pattern STATIC_FIELD = Pattern.compile(
            "(?:(?:private|protected|public|final|volatile|transient)\\s+)*static\\s+"
                    + "[\\w.$<>,?\\[\\]\\s]+\\s+\\w+\\s*(?:\\[\\]\\s*)*[=;]");

    @Override
    public String name() {
        return "autowired-static";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        boolean autowired = false;
        boolean inComment = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (inComment) {
                int end = line.indexOf("*/");
                if (end == -1) {
                    continue;
                }
                inComment = false;
                line = line.substring(end + 2);
            }
            // Strip literals and complete comments before looking for an open block.
            line = TEXT_OR_COMMENT.matcher(line).replaceAll(" ");
            int start = line.indexOf("/*");
            if (start != -1) {
                inComment = true;
                line = line.substring(0, start);
            }
            line = line.trim();
            // Keep annotations until the declaration so the warning points to static.
            Matcher annotation = ANNOTATION.matcher(line);
            while (annotation.lookingAt()) {
                String type = annotation.group(1);
                if (type.equals("Autowired") || type.equals("org.springframework.beans.factory.annotation.Autowired")) {
                    autowired = true;
                }
                line = line.substring(annotation.end());
                annotation.reset(line);
            }
            if (line.isEmpty()) {
                continue;
            }
            if (autowired && STATIC_FIELD.matcher(line).lookingAt()) {
                problems.add(new Problem(file, i + 1, name(),
                        "Spring does not inject static fields. Remove static or use constructor injection."));
            }
            autowired = false;
        }
        return problems;
    }
}

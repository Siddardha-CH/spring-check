package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class FrameOptionsDisabledRule implements Rule {
    private static final Pattern FRAME_OPTIONS_DISABLED = Pattern.compile(
            "\\.frameOptions\\s*\\(\\s*(?:"
                    + "\\)\\s*\\.\\s*disable\\s*\\("
                    + "|(\\w+)\\s*->\\s*\\1\\s*\\.\\s*disable\\s*\\("
                    + "|[\\w.]+\\s*::\\s*disable\\s*\\\\)"
                    + ")");
    // Characters are matched too, so that '"' does not look like the start of a string.
    private static final Pattern TEXT = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*+\"|'(?:\\\\.|[^'\\\\])++'");
    private static final Pattern COMMENT = Pattern.compile("//.*|/\\*.*?(?:\\*/|$)");

    @Override
    public String name() {
        return "frame-options-disabled";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (FRAME_OPTIONS_DISABLED.matcher(code(lines.get(i))).find()) {
                problems.add(new Problem(file, i + 1, name(),
                        "Frame options are turned off, so another site can put your pages in a frame and trick people into clicking on them. Use sameOrigin() instead, which is enough for the H2 console."));
            }
        }
        return problems;
    }

    /** The line without strings and comments. */
    private static String code(String line) {
        if (line.trim().startsWith("*")) {
            return ""; // inside a block comment
        }
        String withoutText = TEXT.matcher(line).replaceAll("\"\"");
        return COMMENT.matcher(withoutText).replaceAll("");
    }
}

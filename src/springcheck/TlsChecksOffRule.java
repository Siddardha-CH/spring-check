package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class TlsChecksOffRule implements Rule {
    private static final Pattern TRUST_ALL = Pattern.compile(
            "\\b(?:InsecureTrustManagerFactory|NoopHostnameVerifier|TrustAllStrategy)\\b");
    // Characters are matched too, so that '"' does not look like the start of a string.
    private static final Pattern TEXT = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*+\"|'(?:\\\\.|[^'\\\\])++'");
    private static final Pattern COMMENT = Pattern.compile("//.*|/\\*.*?(?:\\*/|$)");

    @Override
    public String name() {
        return "tls-checks-off";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.trim().startsWith("import ")) {
                continue; // report the line that uses the class, not the import
            }
            if (TRUST_ALL.matcher(code(line)).find()) {
                problems.add(new Problem(file, i + 1, name(),
                        "This turns off TLS certificate checks, so anyone on the network can pretend to be the other server. Trust the real certificate instead."));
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

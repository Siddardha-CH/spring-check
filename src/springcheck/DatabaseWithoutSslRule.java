package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class DatabaseWithoutSslRule implements Rule {
    // ssl=false / sslmode=disable / useSSL=false, as a URL query parameter.
    private static final Pattern SSL_OFF = Pattern.compile(
            "(?i)[?&;](?:ssl|sslmode|usessl)\\s*=\\s*(?:false|disable|disabled|off|no)(?![a-z0-9_-])");
    // A local database needs no TLS: the connection never leaves the machine.
    private static final Pattern LOCAL_HOST = Pattern.compile(
            "(?i)://(?:[^/@\\s]+@)?(?:localhost\\.?|127\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}|\\[::1\\])(?::\\d+)?(?:[/?#\\s\"']|$)");

    @Override
    public String name() {
        return "database-without-ssl";
    }

    @Override
    public boolean checks(String fileName) {
        if (fileName.contains("src/test")) {
            return false;
        }
        String lower = fileName.toLowerCase(Locale.ROOT);
        return lower.matches(".*/(application|bootstrap)(-[^/]+)?\\.(properties|yml|yaml)")
                || lower.matches("(application|bootstrap)(-[^/]+)?\\.(properties|yml|yaml)");
    }

    @Override
    public List<Problem> run(String fileName, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.startsWith("#") || line.startsWith("!")) {
                continue;
            }
            if (!line.toLowerCase(Locale.ROOT).contains("jdbc:")) {
                continue;
            }
            if (!SSL_OFF.matcher(line).find() || LOCAL_HOST.matcher(line).find()) {
                continue;
            }
            problems.add(new Problem(name(), fileName, i + 1,
                    "The database URL turns SSL off, so traffic between the app and the database "
                            + "is not encrypted. Remove the setting that disables SSL (such as "
                            + "ssl=false or sslmode=disable) so the connection uses TLS."));
        }
        return problems;
    }
}

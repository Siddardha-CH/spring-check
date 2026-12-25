package springcheck;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Flags a database URL in configuration that explicitly turns SSL off. */
final class DatabaseWithoutSslRule implements Rule {
    // ssl=false / sslmode=disable / useSSL=false, as a URL query parameter.
    private static final Pattern SSL_OFF = Pattern.compile(
            "(?i)[?&;](?:ssl|sslmode|usessl)\\s*=\\s*(?:false|disable|disabled|off|no)(?![a-z0-9_-])");
    // A local database needs no TLS: the connection never leaves the machine.
    private static final Pattern LOCAL_HOST = Pattern.compile(
            "(?i)://(?:[^/@\\s]+@)?(?:localhost\\.?|127\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}|\\[::1\\])(?::\\d+)?(?:[/?#\\s\"']|$)");

    @Override
    public String id() {
        return "database-without-ssl";
    }

    @Override
    public void check(SourceFile file, List<Finding> out) {
        String name = file.path().getFileName().toString().toLowerCase(Locale.ROOT);
        if (!name.endsWith(".properties") && !name.endsWith(".yml") && !name.endsWith(".yaml")) {
            return;
        }
        List<String> lines = file.lines();
        for (int i = 0; i < lines.size(); i++) {
            String trimmed = lines.get(i).strip();
            if (trimmed.startsWith("#") || trimmed.startsWith("!")) {
                continue;
            }
            if (!trimmed.toLowerCase(Locale.ROOT).contains("jdbc:")) {
                continue;
            }
            if (!SSL_OFF.matcher(trimmed).find() || LOCAL_HOST.matcher(trimmed).find()) {
                continue;
            }
            out.add(new Finding(Finding.Severity.WARNING, id(), file.path(), i + 1, trimmed,
                    "The database URL turns SSL off, so traffic between the app and the database "
                            + "is not encrypted. Remove the setting that disables SSL (such as "
                            + "ssl=false or sslmode=disable) so the connection uses TLS."));
        }
    }
}

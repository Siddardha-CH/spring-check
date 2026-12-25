package springcheck;

import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The .spring-check file in the folder being checked, which turns rules off. */
public final class ProjectConfig {
    static final String FILE_NAME = ".spring-check";
    private static final Pattern DISABLE = Pattern.compile("disable\\s*=(.*)");

    private ProjectConfig() {
    }

    /** A .spring-check file that cannot be used. The message names the file and the line. */
    static final class ConfigException extends IllegalArgumentException {
        private static final long serialVersionUID = 1L;

        ConfigException(String message) {
            super(message);
        }
    }

    /** The rules the folder's .spring-check file turns off. Nothing if there is no file, or root is a single file. */
    static Set<String> disabledRules(Path root) throws IOException {
        Path file = root.resolve(FILE_NAME).normalize();
        if (!Files.isDirectory(root) || !Files.isRegularFile(file)) {
            return Set.of();
        }
        String text;
        try {
            text = Files.readString(file, StandardCharsets.UTF_8);
        } catch (MalformedInputException error) {
            throw new ConfigException(file + ": not valid UTF-8 text.");
        }
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1); // a byte order mark, which some editors add
        }
        try {
            return parse(text.lines().toList());
        } catch (IllegalArgumentException error) {
            throw new ConfigException(file + ": " + error.getMessage());
        }
    }

    /** The rule names that the lines turn off. Throws IllegalArgumentException for a line it cannot read. */
    static Set<String> parse(List<String> lines) {
        List<String> known = Rules.all().stream().map(Rule::name).toList();
        Set<String> disabled = new TreeSet<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            Matcher setting = DISABLE.matcher(line);
            if (!setting.matches()) {
                throw new IllegalArgumentException("line " + (i + 1) + ": '" + line
                        + "' is not a setting. Write disable=rule-name, or start the line with # for a comment.");
            }
            for (String part : setting.group(1).split(",")) {
                String name = part.trim();
                if (name.isEmpty()) {
                    continue;
                }
                if (!known.contains(name)) {
                    throw new IllegalArgumentException("line " + (i + 1) + ": unknown rule '" + name
                            + "'. Run --list-rules to see the names.");
                }
                disabled.add(name);
            }
        }
        return disabled;
    }
}

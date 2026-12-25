package springcheck;

import java.util.List;

/** Builds JSON text by hand, with no libraries. Other output formats can reuse quote(). */
public final class JsonOutput {
    private JsonOutput() {
    }

    /** One object per problem, in an array. */
    static String problems(List<Problem> problems) {
        return array(problems.stream().map(JsonOutput::problem).toList(), "");
    }

    /** The rule names, in an array. */
    static String names(List<String> names) {
        return array(names.stream().map(JsonOutput::quote).toList(), "");
    }

    /** A JSON string in quotes. Every control character below U+0020 is escaped. */
    static String quote(String text) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.append('"').toString();
    }

    private static String problem(Problem problem) {
        return "{\"file\": " + quote(problem.file())
                + ", \"line\": " + problem.line()
                + ", \"rule\": " + quote(problem.rule())
                + ", \"message\": " + quote(problem.message()) + "}";
    }

    /** An array with one item per line. indent is the indentation of the line that holds the array. */
    static String array(List<String> items, String indent) {
        if (items.isEmpty()) {
            return "[]";
        }
        return "[\n" + indent + "  " + String.join(",\n" + indent + "  ", items) + "\n" + indent + "]";
    }
}

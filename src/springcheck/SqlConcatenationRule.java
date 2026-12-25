package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SqlConcatenationRule implements Rule {
    // A call whose first argument is a string, then "+" and something that is not a string, char or number.
    private static final Pattern CALL = Pattern.compile(
            "\\b(?:query|queryForList|queryForObject|update|execute|createQuery|createNativeQuery)\\s*\\(\\s*"
                    + "(\"[^\"]*\")"
                    + "(?:\\s*\\+\\s*(?:\"[^\"]*\"|'[^']*'|\\d[\\w.]*))*"
                    + "\\s*\\+\\s*(?=[^\\s\"'\\d])");
    // Only text that starts like SQL counts, so that digest.update("a" + x) is not flagged.
    private static final Pattern SQL_START = Pattern.compile(
            "\\s*(?:select|insert|update|delete|merge|with|from|call|exec|execute|create|alter|drop|truncate)(?=[\\s*(\\\\]|$)",
            Pattern.CASE_INSENSITIVE);

    @Override
    public String name() {
        return "sql-concatenation";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        State state = new State();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (buildsSql(line, mask(line, state))) {
                problems.add(new Problem(file, i + 1, name(),
                        "This builds SQL by adding a value to a string, so user input can change the query. Pass values as parameters (?) instead."));
            }
        }
        return problems;
    }

    private static boolean buildsSql(String line, String code) {
        Matcher call = CALL.matcher(code);
        while (call.find()) {
            // The masked code has the same length as the line, so the same positions give the real text.
            String sql = line.substring(call.start(1) + 1, call.end(1) - 1);
            if (SQL_START.matcher(sql).lookingAt()) {
                return true;
            }
        }
        return false;
    }

    /** The line with comments and the inside of strings blanked out, so only code is matched. */
    private static String mask(String line, State state) {
        char[] out = line.toCharArray();
        int i = 0;
        while (i < out.length) {
            if (state.comment) {
                int end = line.indexOf("*/", i);
                blank(out, i, end < 0 ? out.length : end + 2);
                state.comment = end < 0;
                i = end < 0 ? out.length : end + 2;
            } else if (state.textBlock) {
                int end = closingTextBlock(line, i);
                blank(out, i, end < 0 ? out.length : end);
                state.textBlock = end < 0;
                i = end < 0 ? out.length : end + 3;
            } else if (line.startsWith("//", i)) {
                blank(out, i, out.length);
                break;
            } else if (line.startsWith("/*", i)) {
                state.comment = true;
                blank(out, i, i + 2);
                i += 2;
            } else if (line.startsWith("\"\"\"", i)) {
                state.textBlock = true;
                i += 3;
            } else if (line.charAt(i) == '"' || line.charAt(i) == '\'') {
                int end = closingQuote(line, i);
                blank(out, i + 1, end);
                i = end + 1;
            } else {
                i++;
            }
        }
        return new String(out);
    }

    /** The index of the quote that closes the string or char starting at open, or the line length. */
    private static int closingQuote(String line, int open) {
        char quote = line.charAt(open);
        for (int i = open + 1; i < line.length(); i++) {
            if (line.charAt(i) == '\\') {
                i++;
            } else if (line.charAt(i) == quote) {
                return i;
            }
        }
        return line.length();
    }

    /** The index of the closing triple quote of a text block, or -1 if it is not on this line. */
    private static int closingTextBlock(String line, int from) {
        for (int i = from; i < line.length(); i++) {
            if (line.charAt(i) == '\\') {
                i++;
            } else if (line.startsWith("\"\"\"", i)) {
                return i;
            }
        }
        return -1;
    }

    private static void blank(char[] text, int from, int to) {
        for (int i = from; i < to && i < text.length; i++) {
            text[i] = ' ';
        }
    }

    /** Comments and text blocks can continue onto the next line. */
    private static class State {
        boolean comment;
        boolean textBlock;
    }
}

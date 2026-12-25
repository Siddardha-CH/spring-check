package springcheck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TransactionalSelfCallRule implements Rule {
    private static final Pattern TRANSACTIONAL = Pattern.compile(
            "@(?:\\p{javaJavaIdentifierPart}+\\.)*Transactional(?!\\p{javaJavaIdentifierPart})");
    private static final Pattern MODIFIERS = Pattern.compile(
            "^(?:(?:public|protected|private|static|final|synchronized|abstract|native|default|strictfp)\\s+)+");
    private static final Pattern METHOD_HEAD = Pattern.compile(
            "(.*?)\\s*(\\p{javaJavaIdentifierStart}\\p{javaJavaIdentifierPart}*)", Pattern.DOTALL);
    private static final Pattern TYPE_KEYWORD = Pattern.compile("^(?:class|interface|enum|record)\\b");
    private static final Pattern CALL = Pattern.compile("(\\p{javaJavaIdentifierStart}\\p{javaJavaIdentifierPart}*)\\s*\\(");
    // A name after one of these words is a call, not a declaration (for example "return save(row);").
    private static final Set<String> EXPRESSION_WORDS = Set.of("return", "throw", "else", "yield", "assert", "do", "new");

    @Override
    public String name() {
        return "transactional-self-call";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        String code = code(lines);
        Set<String> methods = transactionalMethods(code);
        List<Problem> problems = new ArrayList<>();
        Matcher call = CALL.matcher(code);
        while (call.find()) {
            String method = call.group(1);
            if (methods.contains(method) && isCall(code, call.start(1))) {
                problems.add(new Problem(file, lineOf(code, call.start(1)), name(),
                        method + " is @Transactional, but calling it from its own class skips the proxy, so the transaction does not apply. Move the method to another bean."));
            }
        }
        return problems;
    }

    /** Names of the @Transactional methods that are declared only once in the file. */
    private static Set<String> transactionalMethods(String code) {
        Set<String> annotated = new HashSet<>();
        Matcher found = TRANSACTIONAL.matcher(code);
        while (found.find()) {
            int pos = skipBlanks(code, skipAnnotation(code, found.start()));
            while (pos < code.length() && code.charAt(pos) == '@') {
                pos = skipBlanks(code, skipAnnotation(code, pos));
            }
            int stop = firstOf(code, pos, "(;{}=");
            if (stop < code.length() && code.charAt(stop) == '(') {
                String head = MODIFIERS.matcher(code.substring(pos, stop).trim()).replaceFirst("").trim();
                Matcher method = METHOD_HEAD.matcher(head);
                // No return type means a constructor, and a class-level annotation has "class" before the name.
                if (method.matches() && !method.group(1).isBlank() && !TYPE_KEYWORD.matcher(method.group(1)).find()) {
                    annotated.add(method.group(2));
                }
            }
        }
        // A name declared twice (overloads, or the same name in two classes) could be another method, so skip it.
        Map<String, Integer> declared = new HashMap<>();
        Matcher call = CALL.matcher(code);
        while (call.find()) {
            if (annotated.contains(call.group(1)) && isDeclaration(token(code, call.start(1)))) {
                declared.merge(call.group(1), 1, Integer::sum);
            }
        }
        annotated.removeIf(method -> declared.getOrDefault(method, 0) != 1);
        return annotated;
    }

    /** A call to the name at start that is not a declaration, a new, an annotation or a call on another object. */
    private static boolean isCall(String code, int start) {
        String before = token(code, start);
        if (before.equals(".")) {
            return isThis(code, lastCodeBefore(code, start));
        }
        return !before.isEmpty() && !before.equals("@") && !before.equals("new") && !isDeclaration(before);
    }

    /** Whether a token right before a name means the name is being declared, such as "void" or "List<Row>". */
    private static boolean isDeclaration(String before) {
        return before.equals(">") || before.equals("]")
                || (!before.isEmpty() && Character.isJavaIdentifierStart(before.charAt(0)) && !EXPRESSION_WORDS.contains(before));
    }

    /** Whether the '.' at dot follows "this" and not "Outer.this". */
    private static boolean isThis(String code, int dot) {
        if (!token(code, dot).equals("this")) {
            return false;
        }
        return !token(code, lastCodeBefore(code, dot) - 3).equals(".");
    }

    /** The token right before pos, skipping blanks: a word, "->", or one symbol. Empty at the start of the file. */
    private static String token(String code, int pos) {
        int end = lastCodeBefore(code, pos);
        if (end < 0) {
            return "";
        }
        if (Character.isJavaIdentifierPart(code.charAt(end))) {
            int start = end;
            while (start > 0 && Character.isJavaIdentifierPart(code.charAt(start - 1))) {
                start--;
            }
            return code.substring(start, end + 1);
        }
        if (code.charAt(end) == '>' && end > 0 && code.charAt(end - 1) == '-') {
            return "->";
        }
        return String.valueOf(code.charAt(end));
    }

    /** Index of the last non-blank character before pos, or -1. */
    private static int lastCodeBefore(String code, int pos) {
        int i = pos - 1;
        while (i >= 0 && Character.isWhitespace(code.charAt(i))) {
            i--;
        }
        return i;
    }

    private static int skipBlanks(String code, int i) {
        while (i < code.length() && Character.isWhitespace(code.charAt(i))) {
            i++;
        }
        return i;
    }

    private static int firstOf(String code, int from, String chars) {
        int i = from;
        while (i < code.length() && chars.indexOf(code.charAt(i)) < 0) {
            i++;
        }
        return i;
    }

    /** Skips "@Name" or "@Name(...)" starting at the '@' and returns the index after it. */
    private static int skipAnnotation(String code, int at) {
        int i = at + 1;
        while (i < code.length() && (Character.isJavaIdentifierPart(code.charAt(i)) || code.charAt(i) == '.')) {
            i++;
        }
        int next = skipBlanks(code, i);
        if (next < code.length() && code.charAt(next) == '(') {
            return skipParens(code, next);
        }
        return i;
    }

    /** From the '(' at open, returns the index after the matching ')'. */
    private static int skipParens(String code, int open) {
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            if (code.charAt(i) == '(') {
                depth++;
            } else if (code.charAt(i) == ')' && --depth == 0) {
                return i + 1;
            }
        }
        return code.length();
    }

    /** 1-based line number of an index in the joined code. */
    private static int lineOf(String code, int index) {
        int line = 1;
        for (int i = 0; i < index; i++) {
            if (code.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    /**
     * The file with strings, character literals, comments and text blocks replaced by spaces.
     * Line breaks are kept, so positions and line numbers still match the source.
     */
    private static String code(List<String> lines) {
        String text = String.join("\n", lines);
        StringBuilder code = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            int end;
            if (text.startsWith("//", i)) {
                end = text.indexOf('\n', i);
                end = end < 0 ? text.length() : end;
            } else if (text.startsWith("/*", i)) {
                end = text.indexOf("*/", i + 2);
                end = end < 0 ? text.length() : end + 2;
            } else if (text.startsWith("\"\"\"", i)) {
                end = literalEnd(text, i, "\"\"\"");
            } else if (text.charAt(i) == '"' || text.charAt(i) == '\'') {
                end = literalEnd(text, i, String.valueOf(text.charAt(i)));
            } else {
                code.append(text.charAt(i));
                i++;
                continue;
            }
            for (int k = i; k < end; k++) {
                code.append(text.charAt(k) == '\n' ? '\n' : ' ');
            }
            i = end;
        }
        return code.toString();
    }

    /** The index after the literal that starts at start. A single-quoted literal ends at the line break. */
    private static int literalEnd(String text, int start, String quote) {
        int i = start + quote.length();
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '\\') {
                i += 2;
            } else if (text.startsWith(quote, i)) {
                return i + quote.length();
            } else if (c == '\n' && quote.length() == 1) {
                return i;
            } else {
                i++;
            }
        }
        return text.length();
    }
}

package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MissingValidRule implements Rule {
    private static final Pattern REQUEST_BODY = Pattern.compile("@RequestBody\\b");
    private static final Pattern VALID_ANNOTATION = Pattern.compile("@(?:Valid|Validated)\\b");
    private static final Pattern TYPE = Pattern.compile("^([\\w.]+)\\s*(\\[\\s*])?\\s*(<.*)?", Pattern.DOTALL);
    private static final Pattern BEFORE_TYPE = Pattern.compile("^(?:final\\b|@\\w+(?:\\s*\\([^)]*\\))?)\\s*");

    @Override
    public String name() {
        return "missing-valid";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String trimmed = lines.get(i).trim();
            if (isComment(trimmed)) {
                continue;
            }
            Matcher matcher = REQUEST_BODY.matcher(trimmed);
            while (matcher.find()) {
                String parameter = parameterContext(lines, i, trimmed, matcher.start());
                if (!VALID_ANNOTATION.matcher(parameter).find() && !nothingToValidate(parameter)) {
                    problems.add(new Problem(file, i + 1, name(),
                            "@RequestBody has no @Valid or @Validated. Add @Valid so Spring checks validation rules on the request."));
                }
            }
        }
        return problems;
    }

    private static String parameterContext(List<String> lines, int lineIndex, String trimmed, int matchStart) {
        int start = findParamStart(trimmed, matchStart);
        int end = findParamEnd(trimmed, matchStart);

        StringBuilder paramContext = new StringBuilder();
        if (start == -1 && lineIndex > 0) {
            String prev = lines.get(lineIndex - 1).trim();
            if (!isComment(prev) && prev.startsWith("@")) {
                paramContext.append(prev).append(' ');
            }
        }
        paramContext.append(trimmed, start + 1, end);

        if (end == trimmed.length() && lineIndex + 1 < lines.size()) {
            String next = lines.get(lineIndex + 1).trim();
            if (!isComment(next) && !next.isEmpty()) {
                paramContext.append(' ').append(next);
            }
        }

        return paramContext.toString();
    }

    /**
     * Whether the type after @RequestBody has no fields for @Valid to check,
     * such as String, Map or Set&lt;Long&gt;. A collection of DTOs still counts.
     */
    private static boolean nothingToValidate(String parameter) {
        int at = parameter.indexOf("@RequestBody");
        if (at == -1) {
            return false;
        }
        String rest = parameter.substring(at + "@RequestBody".length()).trim();
        if (rest.startsWith("(")) {
            rest = afterBalancedParens(rest);
        }
        Matcher before = BEFORE_TYPE.matcher(rest);
        while (before.find() && before.end() > 0) {
            rest = rest.substring(before.end()).trim();
            before = BEFORE_TYPE.matcher(rest);
        }
        Matcher type = TYPE.matcher(rest);
        if (!type.find()) {
            return false;
        }
        String simple = simpleName(type.group(1));
        if (simple.equals("byte") && type.group(2) != null) {
            return true;
        }
        if (simple.equals("String") || simple.equals("Object") || simple.equals("JsonNode")
                || simple.equals("ObjectNode") || simple.equals("Map")) {
            return true;
        }
        if ((simple.equals("List") || simple.equals("Set") || simple.equals("Collection"))
                && type.group(3) != null) {
            String element = type.group(3).substring(1).trim()
                    .replaceFirst("^\\?\\s*(?:extends|super)\\s+", "");
            Matcher elementType = TYPE.matcher(element);
            if (elementType.find()) {
                String elementSimple = simpleName(elementType.group(1));
                return elementSimple.equals("String") || elementSimple.equals("Long")
                        || elementSimple.equals("Integer") || elementSimple.equals("UUID");
            }
        }
        return false;
    }

    private static String afterBalancedParens(String text) {
        int depth = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')' && --depth == 0) {
                return text.substring(i + 1).trim();
            }
        }
        return "";
    }

    private static String simpleName(String type) {
        int dot = type.lastIndexOf('.');
        return dot == -1 ? type : type.substring(dot + 1);
    }

    private static int findParamStart(String text, int from) {
        int depth = 0;
        for (int i = from - 1; i >= 0; i--) {
            char c = text.charAt(i);
            if (c == ')') {
                depth++;
            } else if (c == '(') {
                if (depth == 0) {
                    return i;
                }
                depth--;
            } else if (c == ',' && depth == 0) {
                return i;
            }
        }
        return -1;
    }

    private static int findParamEnd(String text, int from) {
        int depth = 0;
        for (int i = from; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                if (depth == 0) {
                    return i;
                }
                depth--;
            } else if (c == ',' && depth == 0) {
                return i;
            }
        }
        return text.length();
    }

    private static boolean isComment(String trimmed) {
        return trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*");
    }
}

package springcheck;

import java.util.ArrayList;
import java.util.List;

public class PostConstructTransactionalRule implements Rule {
    @Override
    public String name() {
        return "post-construct-transactional";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        boolean[] inBlockComment = {false};
        boolean[] inTextBlock = {false};
        boolean hasPostConstruct = false;
        int transactionalLine = -1;
        int parenDepth = 0;

        for (int i = 0; i < lines.size(); i++) {
            String trimmed = stripComments(lines.get(i), inBlockComment, inTextBlock).trim();
            if (trimmed.isEmpty()) {
                continue;
            }

            int pos = 0;
            if (parenDepth > 0) {
                pos = findAnnotationArgsEnd(trimmed, 0, parenDepth);
                if (pos < 0) {
                    parenDepth = updateParenDepth(trimmed, 0, parenDepth);
                    continue;
                }
                parenDepth = 0;
                pos = skipWhitespace(trimmed, pos);
            }

            while (pos < trimmed.length() && trimmed.charAt(pos) == '@') {
                int nameStart = pos + 1;
                int nameEnd = nameStart;
                while (nameEnd < trimmed.length() && isAnnotationNameChar(trimmed.charAt(nameEnd))) {
                    nameEnd++;
                }
                String fullName = trimmed.substring(nameStart, nameEnd);
                String simpleName = fullName.substring(fullName.lastIndexOf('.') + 1);

                if (simpleName.equals("PostConstruct")) {
                    hasPostConstruct = true;
                } else if (simpleName.equals("Transactional") && transactionalLine == -1) {
                    transactionalLine = i + 1;
                }

                pos = skipWhitespace(trimmed, nameEnd);
                if (pos < trimmed.length() && trimmed.charAt(pos) == '(') {
                    int end = findAnnotationArgsEnd(trimmed, pos + 1, 1);
                    if (end < 0) {
                        parenDepth = updateParenDepth(trimmed, pos + 1, 1);
                        pos = trimmed.length();
                        break;
                    }
                    pos = skipWhitespace(trimmed, end);
                }
            }

            if (parenDepth == 0 && pos < trimmed.length()) {
                if (hasPostConstruct && transactionalLine != -1) {
                    problems.add(new Problem(file, transactionalLine, name(),
                            "@Transactional has no effect on a @PostConstruct method, "
                                    + "because Spring calls it before the transaction proxy is in use. "
                                    + "Move the logic to an @EventListener(ApplicationReadyEvent.class) method, "
                                    + "or call another bean."));
                }
                hasPostConstruct = false;
                transactionalLine = -1;
            }
        }
        return problems;
    }

    private static boolean isAnnotationNameChar(char ch) {
        return Character.isJavaIdentifierPart(ch) || ch == '.';
    }

    private static int skipWhitespace(String text, int pos) {
        while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
            pos++;
        }
        return pos;
    }

    private static int findAnnotationArgsEnd(String text, int start, int depth) {
        boolean inString = false;
        boolean inChar = false;
        for (int i = start; i < text.length(); i++) {
            char ch = text.charAt(i);
            if ((inString || inChar) && ch == '\\') {
                i++;
                continue;
            }
            if (!inChar && ch == '"') {
                inString = !inString;
            } else if (!inString && ch == '\'') {
                inChar = !inChar;
            } else if (!inString && !inChar) {
                if (ch == '(') {
                    depth++;
                } else if (ch == ')') {
                    depth--;
                    if (depth == 0) {
                        return i + 1;
                    }
                }
            }
        }
        return -1;
    }

    private static int updateParenDepth(String text, int start, int depth) {
        boolean inString = false;
        boolean inChar = false;
        for (int i = start; i < text.length(); i++) {
            char ch = text.charAt(i);
            if ((inString || inChar) && ch == '\\') {
                i++;
                continue;
            }
            if (!inChar && ch == '"') {
                inString = !inString;
            } else if (!inString && ch == '\'') {
                inChar = !inChar;
            } else if (!inString && !inChar) {
                if (ch == '(') {
                    depth++;
                } else if (ch == ')') {
                    depth--;
                }
            }
        }
        return depth;
    }

    private static String stripComments(String line, boolean[] inBlockComment, boolean[] inTextBlock) {
        StringBuilder out = new StringBuilder();
        boolean inString = false;
        boolean inChar = false;
        int i = 0;
        while (i < line.length()) {
            char ch = line.charAt(i);
            if (inBlockComment[0]) {
                if (ch == '*' && i + 1 < line.length() && line.charAt(i + 1) == '/') {
                    inBlockComment[0] = false;
                    out.append(' ');
                    i += 2;
                } else {
                    i++;
                }
                continue;
            }
            if (inTextBlock[0]) {
                if (ch == '\\') {
                    i += 2;
                } else if (line.startsWith("\"\"\"", i)) {
                    inTextBlock[0] = false;
                    out.append(' ');
                    i += 3;
                } else {
                    i++;
                }
                continue;
            }
            if ((inString || inChar) && ch == '\\') {
                out.append(ch);
                if (i + 1 < line.length()) {
                    out.append(line.charAt(i + 1));
                }
                i += 2;
                continue;
            }
            if (!inString && !inChar && line.startsWith("\"\"\"", i)) {
                inTextBlock[0] = true;
                out.append(' ');
                i += 3;
            } else if (!inChar && ch == '"') {
                inString = !inString;
                out.append(ch);
                i++;
            } else if (!inString && ch == '\'') {
                inChar = !inChar;
                out.append(ch);
                i++;
            } else if (!inString && !inChar && ch == '/' && i + 1 < line.length() && line.charAt(i + 1) == '/') {
                break;
            } else if (!inString && !inChar && ch == '/' && i + 1 < line.length() && line.charAt(i + 1) == '*') {
                inBlockComment[0] = true;
                out.append(' ');
                i += 2;
            } else {
                out.append(ch);
                i++;
            }
        }
        return out.toString();
    }
}

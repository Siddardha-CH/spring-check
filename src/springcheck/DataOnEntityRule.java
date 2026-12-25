package springcheck;

import java.util.ArrayList;
import java.util.List;

public class DataOnEntityRule implements Rule {
    @Override
    public String name() {
        return "data-on-entity";
    }

    @Override
    public boolean checks(String file) {
        return file.endsWith(".java") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        boolean entity = lines.stream().anyMatch(line -> line.trim().matches("@Entity\\b.*"));
        if (!entity) {
            return problems;
        }
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).trim().matches("@Data\\b.*")) {
                problems.add(new Problem(file, i + 1, name(),
                        "@Data on an entity makes equals, hashCode and toString use every field, which can load lazy collections or loop forever. Use @Getter and @Setter instead."));
            }
        }
        return problems;
    }
}

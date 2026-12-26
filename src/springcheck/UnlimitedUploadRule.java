package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class UnlimitedUploadRule implements Rule {
    private static final Pattern UNLIMITED = Pattern.compile(
            "^\\s*spring\\.servlet\\.multipart\\.max-(?:file|request)-size\\s*[=:]\\s*-1\\s*$");

    @Override
    public String name() {
        return "unlimited-upload";
    }

    @Override
    public boolean checks(String file) {
        String name = file.substring(file.lastIndexOf('/') + 1);
        return name.startsWith("application") && name.endsWith(".properties") && !file.contains("src/test/");
    }

    @Override
    public List<Problem> run(String file, List<String> lines) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (UNLIMITED.matcher(lines.get(i)).matches()) {
                problems.add(new Problem(file, i + 1, name(),
                        "The multipart upload limit is -1, so anyone can upload a file of any size and fill the disk or memory. Set a limit such as 10MB."));
            }
        }
        return problems;
    }
}

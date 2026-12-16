import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
public class FileHandler {

    private static final String HEADER = "Type,Name,Location,Condition,ExtraData,MaintenanceScheduled";

    private static final String IDEA_TYPE = "Idea";

    /** Everything stored in one file: the assets and the innovation ideas. */
    public record Loaded(List<Infrastructure> items, List<InovationIdea> ideas) { }

    /** Saves the assets, then the ideas as {@code Idea,title,description,status} rows. */
    public static void save(List<Infrastructure> items, List<InovationIdea> ideas, File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            writer.write(HEADER);
            writer.newLine();
            for (Infrastructure item : items) {
                writer.write(String.join(",",
                        item.getType(),
                        quote(item.getname()),
                        quote(item.getlocation()),
                        String.valueOf(item.getCondition()),
                        item.getExtraData(),
                        String.valueOf(item.isMaintenanceScheduled())));
                writer.newLine();
            }
            for (InovationIdea idea : ideas) {
                writer.write(String.join(",",
                        IDEA_TYPE,
                        quote(idea.getTitle()),
                        quote(idea.getDescreption()),
                        quote(idea.getStatus())));
                writer.newLine();
            }
        }
    }

    /**
     * Reads every record in the file. A bad line stops the load with an
     * InvalidInputException that names the line, so the caller's list is
     * never left half-loaded.
     */
    public static Loaded load(File file) throws IOException {
        List<Infrastructure> items = new ArrayList<>();
        List<InovationIdea> ideas = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank() || (lineNumber == 1 && line.equals(HEADER))) {
                    continue;
                }
                try {
                    if (line.startsWith(IDEA_TYPE + ",")) {
                        ideas.add(parseIdea(line));
                    } else {
                        items.add(parseLine(line));
                    }
                } catch (InvalidInputException | NumberFormatException e) {
                    throw new InvalidInputException("Line " + lineNumber + ": " + e.getMessage());
                }
            }
        }
        return new Loaded(items, ideas);
    }

    private static InovationIdea parseIdea(String line) {
        List<String> fields = splitCsv(line);
        if (fields.size() != 4) {
            throw new InvalidInputException("expected 4 fields in an idea but found " + fields.size());
        }
        InovationIdea idea = new InovationIdea(fields.get(1), fields.get(2), fields.get(3));
        // run the setters so empty values are rejected
        idea.setTitle(fields.get(1));
        idea.setDescreption(fields.get(2));
        idea.setStatus(fields.get(3));
        return idea;
    }

    private static Infrastructure parseLine(String line) {
        List<String> fields = splitCsv(line);
        if (fields.size() != 6) {
            throw new InvalidInputException("expected 6 fields but found " + fields.size());
        }
        String type = fields.get(0);
        String name = fields.get(1);
        String location = fields.get(2);
        int condition = Integer.parseInt(fields.get(3).trim());
        String extra = fields.get(4).trim();
        boolean scheduled = Boolean.parseBoolean(fields.get(5).trim());

        Infrastructure item = createInfrastructure(type, name, location, condition, extra);
        if (scheduled) {
            item.scheduleMaintenance();
        }
        return item;
    }

    /** Builds the right subclass from its type name; used by the file loader and the GUI. */
    public static Infrastructure createInfrastructure(String type, String name, String location,
                                                      int condition, String extra) {
        switch (type) {
            case "Road":
                return new Road(name, location, condition, Double.parseDouble(extra));
            case "Bridge":
                return new Bridge(name, location, condition, Double.parseDouble(extra));
            case "Factory":
                return new Factory(name, location, condition, Integer.parseInt(extra));
            default:
                throw new InvalidInputException("Unknown type: " + type);
        }
    }

    // Wraps text in quotes so names containing commas or quotes survive a save/load.
    private static String quote(String text) {
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private static List<String> splitCsv(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else if (c == '"') {
                    inQuotes = false;
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }
}

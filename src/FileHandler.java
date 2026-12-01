import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Storage layer: saves contacts to contacts.csv and loads them on start.
 * Columns: name, phone, email, address, category, department, notes, favorite
 * Older files with only the first 4 columns still load.
 */
public class FileHandler {
    public static final String HEADER = "name,phone,email,address,category,department,notes,favorite";
    private final Path file;

    public FileHandler(String fileName) { this.file = Paths.get(fileName); }

    public int load(ContactManager manager) {
        if (!Files.exists(file)) return 0;
        int count = 0;
        try (BufferedReader br = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank() || line.startsWith("name,")) continue;   // skip header
                List<String> f = parse(line);
                if (f.size() < 4) continue;
                Contact c = (f.size() >= 8)
                        ? new Contact(f.get(0), f.get(1), f.get(2), f.get(3),
                                      f.get(4), f.get(5), f.get(6), Boolean.parseBoolean(f.get(7)))
                        : new Contact(f.get(0), f.get(1), f.get(2), f.get(3));
                if (manager.addContact(c)) count++;
            }
        } catch (IOException e) {
            System.out.println("[ERROR] Could not read " + file + ": " + e.getMessage());
        }
        return count;
    }

    public boolean save(ContactManager manager) {
        try (BufferedWriter bw = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            bw.write(HEADER);
            bw.newLine();
            for (Contact c : manager.getAllSortedByName()) {
                bw.write(toCsvLine(c));
                bw.newLine();
            }
            return true;
        } catch (IOException e) {
            System.out.println("[ERROR] Could not save " + file + ": " + e.getMessage());
            return false;
        }
    }

    /** One contact as a CSV line (also used for the web "Export CSV" button). */
    public static String toCsvLine(Contact c) {
        return esc(c.getName()) + "," + esc(c.getPhone()) + "," + esc(c.getEmail()) + ","
                + esc(c.getAddress()) + "," + esc(c.getCategory()) + "," + esc(c.getDepartment()) + ","
                + esc(c.getNotes()) + "," + c.isFavorite();
    }

    private static String esc(String s) {
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private static List<String> parse(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                    else inQuotes = false;
                } else cur.append(ch);
            } else if (ch == '"') inQuotes = true;
            else if (ch == ',') { out.add(cur.toString()); cur.setLength(0); }
            else cur.append(ch);
        }
        out.add(cur.toString());
        return out;
    }
}

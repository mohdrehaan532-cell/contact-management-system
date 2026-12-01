import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

/**
 * BACKEND: a small web server for the Hospital Contact Directory.
 * It uses the same ContactManager (Java Collection Framework) and FileHandler
 * (contacts.csv) as the console version.
 *
 * Run:  javac *.java   then   java WebServer
 * Open: http://localhost:8080
 *
 * API
 *   GET    /api/contacts?q=&category=&fav=1&sort=name   list / search / filter / sort
 *   POST   /api/contacts                                add
 *   PUT    /api/contacts                                update
 *   DELETE /api/contacts?phone=...                      delete
 *   POST   /api/favorite?phone=...                      star / unstar
 *   GET    /api/stats                                   counts, departments, recent activity
 *   GET    /api/export                                  download all contacts as CSV
 *   POST   /api/sample                                  add sample hospital contacts
 */
public class WebServer {
    // 10-digit mobile number, or a 3-digit emergency number like 108
    private static final Pattern PHONE = Pattern.compile("\\d{10}|\\d{3}");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private static final ContactManager manager = new ContactManager();
    private static final FileHandler fileHandler = new FileHandler("contacts.csv");

    public static void main(String[] args) throws IOException {
        fileHandler.load(manager);

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", WebServer::handlePage);
        server.createContext("/api/contacts", WebServer::handleContacts);
        server.createContext("/api/favorite", WebServer::handleFavorite);
        server.createContext("/api/stats", WebServer::handleStats);
        server.createContext("/api/export", WebServer::handleExport);
        server.createContext("/api/sample", WebServer::handleSample);
        server.start();

        System.out.println("==================================================================");
        System.out.println("   HOSPITAL CONTACT DIRECTORY  -  JAVA BACKEND IS RUNNING");
        System.out.println("==================================================================");
        System.out.println("  Server      : Java HttpServer on port 8080");
        System.out.println("  Data file   : contacts.csv  (" + manager.size() + " contacts loaded)");
        System.out.println("  Collections : HashMap, TreeMap, HashSet, TreeSet, ArrayDeque, ArrayList");
        System.out.println("  API paths   : GET/POST/PUT/DELETE /api/contacts   POST /api/favorite");
        System.out.println("                GET /api/stats   GET /api/export   POST /api/sample");
        System.out.println("------------------------------------------------------------------");
        System.out.println("  Open http://localhost:8080 in your browser.");
        System.out.println("  Keep this window open. Press Ctrl + C to stop.");
        System.out.println("------------------------------------------------------------------");
        System.out.println("  LIVE REQUESTS (every click on the website shows up here):");
        System.out.println();
    }

    // ---------- Live log in the cmd window ----------
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static void log(String method, String path, String result) {
        System.out.printf("[%s] %-6s %-16s -> %s%n", LocalTime.now().format(TIME), method, path, result);
    }

    // ---------- Frontend: send index.html ----------
    private static void handlePage(HttpExchange ex) throws IOException {
        if (!ex.getRequestURI().getPath().equals("/")) {          // e.g. favicon.ico
            ex.sendResponseHeaders(404, -1);
            ex.close();
            return;
        }
        byte[] html = Files.readAllBytes(Paths.get("index.html"));
        log("GET", "/", "sent the web page (index.html)");
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(200, html.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(html); }
    }

    // ---------- /api/contacts ----------
    private static void handleContacts(HttpExchange ex) throws IOException {
        Map<String, String> query = parse(ex.getRequestURI().getRawQuery());

        switch (ex.getRequestMethod()) {
            case "GET": {
                List<Contact> list = manager.find(
                        query.getOrDefault("q", ""),
                        query.getOrDefault("category", ""),
                        "1".equals(query.get("fav")),
                        query.getOrDefault("sort", "name"));
                String what = query.getOrDefault("q", "").isEmpty() ? "list" : "search \"" + query.get("q") + "\"";
                if (!query.getOrDefault("category", "").isEmpty()) what += ", category " + query.get("category");
                log("GET", "/api/contacts", what + " -> " + list.size() + " contact(s)   [HashMap, TreeMap, Comparator]");
                send(ex, 200, contactsJson(list));
                return;
            }
            case "POST": {
                Map<String, String> f = parse(body(ex));
                String error = validate(f);
                String phone = f.getOrDefault("phone", "").trim();
                String email = f.getOrDefault("email", "").trim();
                if (error == null && manager.phoneExists(phone)) error = "This phone number is already saved.";
                if (error == null && manager.emailExists(email)) error = "This email is already saved.";
                if (error != null) { log("POST", "/api/contacts", "REJECTED: " + error); sendMessage(ex, 400, error); return; }

                Contact c = new Contact(f.get("name").trim(), phone, email,
                        get(f, "address"), get(f, "category"), get(f, "department"),
                        get(f, "notes"), "true".equals(f.get("favorite")));
                manager.addContact(c);
                fileHandler.save(manager);
                log("POST", "/api/contacts", "added " + c.getName() + "   [HashMap.put, HashSet.add, TreeMap] saved to contacts.csv");
                sendMessage(ex, 200, c.getName() + " added.");
                return;
            }
            case "PUT": {
                Map<String, String> f = parse(body(ex));
                String error = validate(f);
                String phone = f.getOrDefault("phone", "").trim();
                if (error != null) { log("PUT", "/api/contacts", "REJECTED: " + error); sendMessage(ex, 400, error); return; }
                if (!manager.phoneExists(phone)) { sendMessage(ex, 404, "Contact not found."); return; }

                boolean ok = manager.updateContact(phone, f.get("name").trim(), get(f, "email"),
                        get(f, "address"), get(f, "category"), get(f, "department"), get(f, "notes"));
                if (!ok) { sendMessage(ex, 400, "This email is already saved for another contact."); return; }
                fileHandler.save(manager);
                log("PUT", "/api/contacts", "updated " + f.get("name").trim() + "   [HashMap.get, TreeMap] saved to contacts.csv");
                sendMessage(ex, 200, "Contact updated.");
                return;
            }
            case "DELETE": {
                Contact c = manager.searchByPhone(query.getOrDefault("phone", ""));
                if (c == null) { sendMessage(ex, 404, "Contact not found."); return; }
                manager.deleteContact(c.getPhone());
                fileHandler.save(manager);
                log("DELETE", "/api/contacts", "deleted " + c.getName() + "   [HashMap.remove, HashSet.remove, Iterator] saved to contacts.csv");
                sendMessage(ex, 200, c.getName() + " deleted.");
                return;
            }
            default:
                sendMessage(ex, 405, "Method not allowed.");
        }
    }

    // ---------- /api/favorite ----------
    private static void handleFavorite(HttpExchange ex) throws IOException {
        Boolean now = manager.toggleFavorite(parse(ex.getRequestURI().getRawQuery()).getOrDefault("phone", ""));
        if (now == null) { sendMessage(ex, 404, "Contact not found."); return; }
        fileHandler.save(manager);
        log("POST", "/api/favorite", (now ? "starred" : "unstarred") + " a contact   [HashSet favorites]");
        sendMessage(ex, 200, now ? "Added to favorites." : "Removed from favorites.");
    }

    // ---------- /api/stats ----------
    private static void handleStats(HttpExchange ex) throws IOException {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"total\":").append(manager.size());
        sb.append(",\"favorites\":").append(manager.favoriteCount());
        sb.append(",\"categories\":{");
        boolean first = true;
        for (Map.Entry<String, Integer> e : manager.countByCategory().entrySet()) {
            if (!first) sb.append(",");
            sb.append(q(e.getKey())).append(":").append(e.getValue());
            first = false;
        }
        sb.append("},\"departments\":").append(stringsJson(manager.departments()));
        sb.append(",\"recent\":").append(stringsJson(manager.recentActivity()));
        sb.append("}");
        log("GET", "/api/stats", manager.size() + " total, " + manager.favoriteCount() + " favorites   [category index, TreeSet, ArrayDeque]");
        send(ex, 200, sb.toString());
    }

    // ---------- /api/export ----------
    private static void handleExport(HttpExchange ex) throws IOException {
        StringBuilder csv = new StringBuilder(FileHandler.HEADER).append("\r\n");
        for (Contact c : manager.getAllSortedByName()) csv.append(FileHandler.toCsvLine(c)).append("\r\n");
        byte[] bytes = csv.toString().getBytes(StandardCharsets.UTF_8);
        log("GET", "/api/export", "sent " + manager.size() + " contacts as a CSV file   [ArrayList sorted A-Z]");
        ex.getResponseHeaders().set("Content-Type", "text/csv; charset=utf-8");
        ex.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"hospital-contacts.csv\"");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    // ---------- /api/sample ----------
    private static void handleSample(HttpExchange ex) throws IOException {
        String[][] sample = {
            // name, phone, email, address, category, department, notes, favorite
            {"Ambulance (108)", "108", "", "", "Ambulance", "Emergency", "Free 24x7 government ambulance", "true"},
            {"Emergency Ward", "9845012311", "emergency@citycare.example", "Ground Floor, Block A", "Emergency", "Emergency", "Casualty desk, open 24x7", "true"},
            {"Hospital Ambulance", "9845012310", "", "Main Gate", "Ambulance", "Emergency", "ICU ambulance with oxygen", "false"},
            {"Dr. Ananya Rao", "9845012301", "ananya.rao@citycare.example", "Block A, Room 204", "Doctor", "Cardiology", "OPD Mon-Sat, 10am-2pm", "true"},
            {"Dr. Vikram Shetty", "9845012302", "vikram.shetty@citycare.example", "Block B, Room 110", "Doctor", "Orthopedics", "Surgery days: Tue, Thu", "false"},
            {"Dr. Farah Khan", "9845012303", "farah.khan@citycare.example", "Block C, Room 015", "Doctor", "Pediatrics", "On call this weekend", "false"},
            {"Sister Mary Joseph", "9845012304", "mary.joseph@citycare.example", "ICU, 2nd Floor", "Nurse", "ICU", "Night shift lead", "false"},
            {"Rahul Verma", "9845012305", "reception@citycare.example", "Main Lobby", "Staff", "Reception", "Front desk, 24x7", "false"},
            {"Blood Bank", "9845012312", "bloodbank@citycare.example", "Block D, Ground Floor", "Lab", "Blood Bank", "All blood groups, call before visiting", "false"},
            {"Pathology Lab", "9845012314", "lab@citycare.example", "Block D, 1st Floor", "Lab", "Pathology", "Reports ready after 4pm", "false"},
            {"City Pharmacy", "9845012313", "pharmacy@citycare.example", "Near Main Gate", "Pharmacy", "Pharmacy", "Open 24x7", "false"},
            {"Suresh Kumar", "9845012320", "", "Ward 3, Bed 12", "Patient", "General Ward", "Father of patient in Bed 12", "false"},
        };
        int added = 0;
        for (String[] s : sample) {
            if (manager.phoneExists(s[1]) || manager.emailExists(s[2])) continue;   // skip ones already there
            if (manager.addContact(new Contact(s[0], s[1], s[2], s[3], s[4], s[5], s[6], Boolean.parseBoolean(s[7]))))
                added++;
        }
        fileHandler.save(manager);
        log("POST", "/api/sample", added + " sample contacts added");
        sendMessage(ex, 200, added == 0 ? "Sample contacts are already loaded." : added + " sample contacts added.");
    }

    // ---------- Helpers ----------
    private static String validate(Map<String, String> f) {
        String name = f.getOrDefault("name", "").trim();
        String phone = f.getOrDefault("phone", "").trim();
        String email = f.getOrDefault("email", "").trim();
        if (name.isEmpty()) return "Name cannot be empty.";
        if (!PHONE.matcher(phone).matches()) return "Phone must be 10 digits (or a 3-digit emergency number like 108).";
        if (!email.isEmpty() && !EMAIL.matcher(email).matches()) return "Email format is not valid.";
        return null;
    }

    private static String get(Map<String, String> f, String key) {
        return f.getOrDefault(key, "").trim();
    }

    private static String body(HttpExchange ex) throws IOException {
        return new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static Map<String, String> parse(String s) {
        Map<String, String> map = new HashMap<>();
        if (s == null || s.isEmpty()) return map;
        for (String pair : s.split("&")) {
            String[] kv = pair.split("=", 2);
            map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return map;
    }

    private static String contactsJson(List<Contact> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            Contact c = list.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"name\":").append(q(c.getName()))
              .append(",\"phone\":").append(q(c.getPhone()))
              .append(",\"email\":").append(q(c.getEmail()))
              .append(",\"address\":").append(q(c.getAddress()))
              .append(",\"category\":").append(q(c.getCategory()))
              .append(",\"department\":").append(q(c.getDepartment()))
              .append(",\"notes\":").append(q(c.getNotes()))
              .append(",\"favorite\":").append(c.isFavorite()).append("}");
        }
        return sb.append("]").toString();
    }

    private static String stringsJson(Collection<String> items) {
        StringBuilder sb = new StringBuilder("[");
        for (String s : items) {
            if (sb.length() > 1) sb.append(",");
            sb.append(q(s));
        }
        return sb.append("]").toString();
    }

    private static String q(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (ch < 0x20) sb.append(String.format("\\u%04x", (int) ch));
                    else sb.append(ch);
            }
        }
        return sb.append("\"").toString();
    }

    private static void sendMessage(HttpExchange ex, int code, String msg) throws IOException {
        send(ex, code, "{\"message\":" + q(msg) + "}");
    }

    private static void send(HttpExchange ex, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }
}

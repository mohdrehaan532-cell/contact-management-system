import java.util.*;
import java.util.regex.Pattern;

/**
 * Presentation layer: menu-driven console UI.
 */
public class Main {
    private static final Pattern PHONE = Pattern.compile("\\d{10}");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private static final Scanner sc = new Scanner(System.in);
    private static final ContactManager manager = new ContactManager();
    private static final FileHandler fileHandler = new FileHandler("contacts.csv");

    public static void main(String[] args) {
        int loaded = fileHandler.load(manager);
        System.out.println("Loaded " + loaded + " contact(s) from contacts.csv");

        while (true) {
            System.out.println();
            System.out.println("===== CONTACT MANAGEMENT SYSTEM =====");
            System.out.println("1.Add  2.View  3.Search  4.Update");
            System.out.println("5.Delete  6.Sort  7.Save & Exit");
            String choice = ask("Enter choice: ");
            if (choice == null) choice = "7";            // input ended -> save & exit

            switch (choice) {
                case "1": add(); break;
                case "2": view(); break;
                case "3": search(); break;
                case "4": update(); break;
                case "5": delete(); break;
                case "6": sort(); break;
                case "7":
                    if (fileHandler.save(manager))
                        System.out.println("[OK] " + manager.size() + " contact(s) saved to contacts.csv. Goodbye!");
                    return;
                default:
                    System.out.println("[ERROR] Please enter a number from 1 to 7.");
            }
        }
    }

    private static String ask(String prompt) {
        System.out.print(prompt);
        if (!sc.hasNextLine()) { System.out.println(); return null; }
        return sc.nextLine().trim();
    }

    private static void add() {
        String name = ask("Name   : ");
        if (name == null || name.isEmpty()) { System.out.println("[ERROR] Name cannot be empty."); return; }

        String phone = ask("Phone  : ");
        if (phone == null || !PHONE.matcher(phone).matches()) {
            System.out.println("[ERROR] Phone must be exactly 10 digits."); return;
        }
        if (manager.phoneExists(phone)) { System.out.println("[ERROR] Duplicate phone number."); return; }

        String email = ask("Email  : ");
        if (email == null || !EMAIL.matcher(email).matches()) {
            System.out.println("[ERROR] Invalid email format."); return;
        }
        if (manager.emailExists(email)) { System.out.println("[ERROR] Duplicate email."); return; }

        String address = ask("Address: ");
        if (address == null) address = "";

        if (manager.addContact(new Contact(name, phone, email, address)))
            System.out.println("[OK] Contact added successfully.");
        else
            System.out.println("[ERROR] Could not add contact (duplicate).");
    }

    private static void view() {
        printList(manager.getAllSortedByName());
    }

    private static void search() {
        String type = ask("Search by 1.Phone  2.Name : ");
        if ("1".equals(type)) {
            String phone = ask("Search phone: ");
            Contact c = phone == null ? null : manager.searchByPhone(phone);
            System.out.println(c == null ? "No contact found." : c.toString());
        } else if ("2".equals(type)) {
            String prefix = ask("Search name: ");
            if (prefix == null || prefix.isEmpty()) { System.out.println("[ERROR] Enter at least one letter."); return; }
            printList(manager.searchByName(prefix));
        } else {
            System.out.println("[ERROR] Choose 1 or 2.");
        }
    }

    private static void update() {
        String phone = ask("Phone of contact to update: ");
        Contact c = phone == null ? null : manager.searchByPhone(phone);
        if (c == null) { System.out.println("[ERROR] No contact with that phone."); return; }
        System.out.println("Current: " + c);
        System.out.println("(Press Enter to keep the old value)");

        String name = ask("New name   : ");
        String email = ask("New email  : ");
        String address = ask("New address: ");

        if (email != null && !email.isEmpty() && !EMAIL.matcher(email).matches()) {
            System.out.println("[ERROR] Invalid email format."); return;
        }
        boolean ok = manager.updateContact(phone,
                blankToNull(name), blankToNull(email), blankToNull(address));
        System.out.println(ok ? "[OK] Contact updated." : "[ERROR] Duplicate email.");
    }

    private static void delete() {
        String phone = ask("Phone of contact to delete: ");
        boolean ok = phone != null && manager.deleteContact(phone);
        System.out.println(ok ? "[OK] Contact deleted." : "[ERROR] No contact with that phone.");
    }

    private static void sort() {
        String by = ask("Sort by 1.Name  2.Email : ");
        if ("1".equals(by)) printList(manager.getAllSortedByName());
        else if ("2".equals(by)) printList(manager.getAllSortedByEmail());
        else System.out.println("[ERROR] Choose 1 or 2.");
    }

    private static void printList(List<Contact> list) {
        if (list.isEmpty()) { System.out.println("No contacts found."); return; }
        System.out.println("---------------------------------------------");
        for (Contact c : list) System.out.println(c);
        System.out.println("---------------------------------------------");
        System.out.println(list.size() + " contact(s)");
    }

    private static String blankToNull(String s) {
        return (s == null || s.isEmpty()) ? null : s;
    }
}

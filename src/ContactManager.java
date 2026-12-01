import java.util.*;

/**
 * Service layer: all contact operations using the Java Collection Framework.
 *
 *   HashMap<String, Contact>          main store, key = phone number      (O(1) lookup)
 *   HashSet<String>                   emails, blocks duplicates           (O(1) check)
 *   TreeMap<String, List<Contact>>    name index in A-Z order             (prefix search)
 *   HashMap<String, Set<String>>      category index: category -> phones  (fast filter)
 *   HashSet<String>                   favorite phone numbers              (O(1) check)
 *   ArrayDeque<String>                recent activity, newest first       (fixed size log)
 *   TreeSet<String>                   departments, unique and sorted
 *   ArrayList + Comparator            sorted listings
 *   Iterator                          safe removal while looping
 */
public class ContactManager {
    public static final List<String> CATEGORIES = List.of(
            "Doctor", "Nurse", "Staff", "Ambulance", "Emergency", "Pharmacy", "Lab", "Patient", "Other");
    private static final int MAX_RECENT = 8;

    private final Map<String, Contact> contacts = new HashMap<>();
    private final Set<String> emails = new HashSet<>();
    private final TreeMap<String, List<Contact>> nameIndex = new TreeMap<>();
    private final Map<String, Set<String>> categoryIndex = new HashMap<>();
    private final Set<String> favorites = new HashSet<>();
    private final Deque<String> recent = new ArrayDeque<>();

    private String key(Contact c) { return c.getName().toLowerCase(); }

    public boolean phoneExists(String phone) { return contacts.containsKey(phone); }

    public boolean emailExists(String email) {
        return !email.isEmpty() && emails.contains(email.toLowerCase());
    }

    public int size() { return contacts.size(); }

    // ---------------- Add ----------------

    /** Adds a contact. Returns false if phone or email is a duplicate. */
    public boolean addContact(Contact c) {
        if (contacts.containsKey(c.getPhone()))
            return false;                                         // duplicate phone
        if (!c.getEmail().isEmpty() && !emails.add(c.getEmail().toLowerCase()))
            return false;                                         // duplicate email
        if (!CATEGORIES.contains(c.getCategory())) c.setCategory("Other");

        contacts.put(c.getPhone(), c);
        nameIndex.computeIfAbsent(key(c), k -> new ArrayList<>()).add(c);
        categoryIndex.computeIfAbsent(c.getCategory(), k -> new HashSet<>()).add(c.getPhone());
        if (c.isFavorite()) favorites.add(c.getPhone());
        log("Added " + c.getName());
        return true;
    }

    // ---------------- Search ----------------

    /** O(1) average lookup using HashMap. */
    public Contact searchByPhone(String phone) {
        return contacts.get(phone);
    }

    /** Prefix search on names using TreeMap.subMap(). */
    public List<Contact> searchByName(String prefix) {
        String p = prefix.toLowerCase();
        List<Contact> out = new ArrayList<>();
        nameIndex.subMap(p, p + '￿').values().forEach(out::addAll);
        return out;
    }

    /**
     * Search + filter + sort used by the web page.
     *  q        : text typed in the search box (name, phone, email, department or notes)
     *  category : "" for all, or one of CATEGORIES
     *  favOnly  : only starred contacts
     *  sort     : name | email | category | department
     * Favorites always come first.
     */
    public List<Contact> find(String q, String category, boolean favOnly, String sort) {
        q = q.trim().toLowerCase();
        Collection<Contact> start;

        if (q.isEmpty()) {
            start = contacts.values();
        } else if (contacts.containsKey(q)) {                     // exact phone: HashMap O(1)
            start = List.of(contacts.get(q));
        } else {
            Set<Contact> found = new LinkedHashSet<>(searchByName(q));   // TreeMap prefix first
            for (Contact c : contacts.values()) {                 // then anything that contains q
                if (c.getName().toLowerCase().contains(q) || c.getPhone().contains(q)
                        || c.getEmail().toLowerCase().contains(q)
                        || c.getDepartment().toLowerCase().contains(q)
                        || c.getNotes().toLowerCase().contains(q)) {
                    found.add(c);
                }
            }
            start = found;
        }

        Set<String> inCategory = category.isEmpty() ? null
                : categoryIndex.getOrDefault(category, Collections.emptySet());

        List<Contact> list = new ArrayList<>();
        for (Contact c : start) {
            if (inCategory != null && !inCategory.contains(c.getPhone())) continue;
            if (favOnly && !favorites.contains(c.getPhone())) continue;
            list.add(c);
        }

        Comparator<Contact> by;
        switch (sort) {
            case "email":      by = Comparator.comparing(Contact::getEmail, String.CASE_INSENSITIVE_ORDER); break;
            case "category":   by = Comparator.comparing(Contact::getCategory).thenComparing(Comparator.naturalOrder()); break;
            case "department": by = Comparator.comparing(Contact::getDepartment, String.CASE_INSENSITIVE_ORDER)
                                              .thenComparing(Comparator.naturalOrder()); break;
            default:           by = Comparator.naturalOrder();     // name, using compareTo()
        }
        Comparator<Contact> favFirst = Comparator.comparing(c -> !favorites.contains(c.getPhone()));
        list.sort(favFirst.thenComparing(by));
        return list;
    }

    // ---------------- Update ----------------

    /** Console version: updates name / email / address (null keeps the old value). */
    public boolean updateContact(String phone, String newName, String newEmail, String newAddress) {
        Contact c = contacts.get(phone);
        if (c == null) return false;
        return updateContact(phone,
                newName == null ? c.getName() : newName,
                newEmail == null ? c.getEmail() : newEmail,
                newAddress == null ? c.getAddress() : newAddress,
                c.getCategory(), c.getDepartment(), c.getNotes());
    }

    /** Web version: updates every field except the phone (the HashMap key). */
    public boolean updateContact(String phone, String name, String email, String address,
                                 String category, String department, String notes) {
        Contact c = contacts.get(phone);
        if (c == null) return false;

        if (!email.equalsIgnoreCase(c.getEmail())) {
            if (emailExists(email)) return false;                 // email taken
            if (!c.getEmail().isEmpty()) emails.remove(c.getEmail().toLowerCase());
            if (!email.isEmpty()) emails.add(email.toLowerCase());
            c.setEmail(email);
        }
        if (!name.equals(c.getName())) {
            removeFromIndex(c);
            c.setName(name);
            nameIndex.computeIfAbsent(key(c), k -> new ArrayList<>()).add(c);
        }
        if (!CATEGORIES.contains(category)) category = "Other";
        if (!category.equals(c.getCategory())) {
            categoryIndex.get(c.getCategory()).remove(phone);
            categoryIndex.computeIfAbsent(category, k -> new HashSet<>()).add(phone);
            c.setCategory(category);
        }
        c.setAddress(address);
        c.setDepartment(department);
        c.setNotes(notes);
        log("Updated " + c.getName());
        return true;
    }

    /** Stars or un-stars a contact. Returns the new state, or null if not found. */
    public Boolean toggleFavorite(String phone) {
        Contact c = contacts.get(phone);
        if (c == null) return null;
        boolean now = !favorites.contains(phone);
        if (now) favorites.add(phone); else favorites.remove(phone);
        c.setFavorite(now);
        log((now ? "Starred " : "Unstarred ") + c.getName());
        return now;
    }

    // ---------------- Delete ----------------

    /** Removes the contact from all collections. */
    public boolean deleteContact(String phone) {
        Contact c = contacts.remove(phone);
        if (c == null) return false;
        if (!c.getEmail().isEmpty()) emails.remove(c.getEmail().toLowerCase());
        removeFromIndex(c);
        categoryIndex.get(c.getCategory()).remove(phone);
        favorites.remove(phone);
        log("Deleted " + c.getName());
        return true;
    }

    /** Safe removal while looping, using an Iterator. */
    private void removeFromIndex(Contact c) {
        List<Contact> list = nameIndex.get(key(c));
        if (list == null) return;
        Iterator<Contact> it = list.iterator();
        while (it.hasNext()) {
            if (it.next().equals(c)) it.remove();
        }
        if (list.isEmpty()) nameIndex.remove(key(c));
    }

    // ---------------- Lists and stats ----------------

    /** All contacts in natural (A-Z by name) order using Comparable. */
    public List<Contact> getAllSortedByName() {
        List<Contact> list = new ArrayList<>(contacts.values());
        Collections.sort(list);
        return list;
    }

    /** All contacts sorted by email using a Comparator. */
    public List<Contact> getAllSortedByEmail() {
        List<Contact> list = new ArrayList<>(contacts.values());
        list.sort(Comparator.comparing(Contact::getEmail, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    /** How many contacts in each category (read from the category index). */
    public Map<String, Integer> countByCategory() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String cat : CATEGORIES)
            counts.put(cat, categoryIndex.getOrDefault(cat, Collections.emptySet()).size());
        return counts;
    }

    /** Unique departments in A-Z order (TreeSet removes duplicates and sorts). */
    public Set<String> departments() {
        Set<String> set = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Contact c : contacts.values())
            if (!c.getDepartment().isEmpty()) set.add(c.getDepartment());
        return set;
    }

    public int favoriteCount() { return favorites.size(); }

    /** Last few actions, newest first. */
    public List<String> recentActivity() { return new ArrayList<>(recent); }

    private void log(String message) {
        recent.addFirst(message);
        if (recent.size() > MAX_RECENT) recent.removeLast();
    }

    public Collection<Contact> getAll() { return contacts.values(); }
}

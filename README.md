# Contact Management System (Java Collection Framework)

Menu-driven console app to add, view, search, update, delete and sort contacts.

- `HashMap<String, Contact>`: main store, key = phone number, O(1) lookup
- `TreeMap<String, List<Contact>>`: name index in A-Z order for prefix search
- `HashSet<String>`: blocks duplicate emails
- `ArrayList` + `Comparator`: sorted listings
- `contacts.csv`: loaded on start, saved on exit

## Get the code
```
git clone https://github.com/mohdrehaan532-cell/contact-management-system.git
cd contact-management-system/src
```

## How to run
Windows: double-click `run.bat`

Or from a terminal:
```
cd contact-management-system/src
javac *.java
java Main
```
Requires JDK 17 or later.

## Web version: Hospital Contact Directory (frontend + backend)
- Backend: `src/WebServer.java` (Java built-in HttpServer, uses the same ContactManager)
- Frontend: `src/index.html` (HTML + CSS + JavaScript)

Features: categories (Doctor, Nurse, Staff, Ambulance, Emergency, Pharmacy, Lab, Patient, Other),
departments, notes, favorites, emergency quick dial, search, filters, sort, Call / WhatsApp / Email
buttons, recent activity, stats, CSV export, sample hospital data, works on mobile.

Collections used: HashMap, HashSet, TreeMap, TreeSet, ArrayDeque, LinkedHashMap, LinkedHashSet,
ArrayList + Comparator, Iterator.

Windows: double-click `run-web.bat`, then open http://localhost:8080

Or from a terminal:
```
cd contact-management-system/src
javac *.java
java WebServer
```

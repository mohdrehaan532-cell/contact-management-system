/**
 * Model class: one contact.
 * Basic fields: name, phone, email, address.
 * Hospital fields: category (Doctor, Nurse, Ambulance ...), department, notes, favorite.
 * Two contacts are equal if their phone numbers match.
 */
public class Contact implements Comparable<Contact> {
    private String name, phone, email, address;
    private String category, department, notes;
    private boolean favorite;

    // Used by the console version (basic contact)
    public Contact(String name, String phone, String email, String address) {
        this(name, phone, email, address, "Other", "", "", false);
    }

    // Used by the web version (full hospital contact)
    public Contact(String name, String phone, String email, String address,
                   String category, String department, String notes, boolean favorite) {
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.category = category;
        this.department = department;
        this.notes = notes;
        this.favorite = favorite;
    }

    public String getName()       { return name; }
    public String getPhone()      { return phone; }
    public String getEmail()      { return email; }
    public String getAddress()    { return address; }
    public String getCategory()   { return category; }
    public String getDepartment() { return department; }
    public String getNotes()      { return notes; }
    public boolean isFavorite()   { return favorite; }

    public void setName(String name)             { this.name = name; }
    public void setEmail(String email)           { this.email = email; }
    public void setAddress(String address)       { this.address = address; }
    public void setCategory(String category)     { this.category = category; }
    public void setDepartment(String department) { this.department = department; }
    public void setNotes(String notes)           { this.notes = notes; }
    public void setFavorite(boolean favorite)    { this.favorite = favorite; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Contact)) return false;
        return phone.equals(((Contact) o).phone);
    }

    @Override
    public int hashCode() { return phone.hashCode(); }

    @Override
    public int compareTo(Contact other) {
        return name.compareToIgnoreCase(other.name);
    }

    @Override
    public String toString() {
        return name + " | " + phone + " | " + email + " | " + address;
    }
}

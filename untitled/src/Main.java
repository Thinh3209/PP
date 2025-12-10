import java.util.*;

/**
 * StudentApp.java
 * Simple console application to manage students:
 * - Add student
 * - Search by last name
 * - Edit by full name (handles duplicates)
 * - List all students
 * - Delete student
 *
 * Uses ArrayList + maps to keep lookups efficient for editing/searching by names.
 */
public class Main {
    public static void main(String[] args) {
        StudentManager manager = new StudentManager();
        manager.run();
    }
}

/** Student data class */
class Student {
    private final String id; // unique id
    private String firstName;
    private String lastName;
    private int age;
    private String email;

    public Student(String firstName, String lastName, int age, String email) {
        this.id = UUID.randomUUID().toString();
        this.firstName = safeTrim(firstName);
        this.lastName = safeTrim(lastName);
        this.age = age;
        this.email = safeTrim(email);
    }

    private String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    public String getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getFullName() { return (firstName + " " + lastName).trim(); }
    public int getAge() { return age; }
    public String getEmail() { return email; }

    public void setFirstName(String firstName) { this.firstName = safeTrim(firstName); }
    public void setLastName(String lastName) { this.lastName = safeTrim(lastName); }
    public void setAge(int age) { this.age = age; }
    public void setEmail(String email) { this.email = safeTrim(email); }

    @Override
    public String toString() {
        return String.format("ID: %s | Name: %s %s | Age: %d | Email: %s",
                id, firstName, lastName, age, email);
    }
}

/** Manager class handling data and user interface */
class StudentManager {
    private final Scanner scanner = new Scanner(System.in);
    private final List<Student> students = new ArrayList<>();
    // Indexes for faster lookup
    private final Map<String, List<Student>> fullNameIndex = new HashMap<>();
    private final Map<String, List<Student>> lastNameIndex = new HashMap<>();

    public void run() {
        System.out.println("==== Student Management Program ====");
        boolean exit = false;
        while (!exit) {
            printMenu();
            String choice = prompt("Choose an option");
            switch (choice) {
                case "1" -> addStudentInteractive();
                case "2" -> searchByLastNameInteractive();
                case "3" -> editByFullNameInteractive();
                case "4" -> listAllStudents();
                case "5" -> deleteStudentInteractive();
                case "0" -> {
                    exit = true;
                    System.out.println("Exiting program. Goodbye!");
                }
                default -> System.out.println("Invalid option, try again.");
            }
        }
        scanner.close();
    }

    private void printMenu() {
        System.out.println("\nMenu:");
        System.out.println("1. Add a student");
        System.out.println("2. Search students by LAST name");
        System.out.println("3. Edit student by FULL name");
        System.out.println("4. List all students");
        System.out.println("5. Delete a student by ID");
        System.out.println("0. Exit");
    }

    /* ---------- Interactive operations ---------- */

    private void addStudentInteractive() {
        System.out.println("\n--- Add Student ---");
        String first = promptNonEmpty("First name");
        String last = promptNonEmpty("Last name");
        int age = promptInt("Age", 0, 150);
        String email = promptEmail("Email (or blank to skip)");
        Student s = new Student(first, last, age, email);
        addStudent(s);
        System.out.println("Student added:\n" + s);
    }

    private void searchByLastNameInteractive() {
        System.out.println("\n--- Search by LAST Name ---");
        String last = promptNonEmpty("Enter last name to search");
        List<Student> results = searchByLastName(last);
        if (results.isEmpty()) {
            System.out.println("No students found with last name: " + last);
        } else {
            System.out.println("Found " + results.size() + " student(s):");
            results.forEach(st -> System.out.println(" - " + st));
        }
    }

    private void editByFullNameInteractive() {
        System.out.println("\n--- Edit by FULL Name ---");
        String full = promptNonEmpty("Enter full name (first and last) to search");
        List<Student> matches = searchByFullName(full);

        if (matches.isEmpty()) {
            System.out.println("No students found with full name: " + full);
            return;
        }

        if (matches.size() == 1) {
            Student s = matches.get(0);
            System.out.println("One match found: " + s);
            editStudentInteractive(s);
        } else {
            System.out.println("Multiple matches found. Select by ID from the list:");
            matches.forEach(st -> System.out.println(" - " + st));
            String id = promptNonEmpty("Enter the ID of the student to edit");
            Optional<Student> opt = matches.stream().filter(st -> st.getId().equals(id)).findFirst();
            if (opt.isPresent()) {
                editStudentInteractive(opt.get());
            } else {
                System.out.println("Invalid ID chosen. Returning to menu.");
            }
        }
    }

    private void deleteStudentInteractive() {
        System.out.println("\n--- Delete Student ---");
        String id = promptNonEmpty("Enter student ID to delete");
        Optional<Student> opt = students.stream().filter(s -> s.getId().equals(id)).findFirst();
        if (opt.isEmpty()) {
            System.out.println("No student found with ID: " + id);
            return;
        }
        Student s = opt.get();
        System.out.println("Found: " + s);
        String confirm = prompt("Type YES to confirm deletion");
        if ("YES".equalsIgnoreCase(confirm)) {
            removeStudent(s);
            System.out.println("Student deleted.");
        } else {
            System.out.println("Deletion canceled.");
        }
    }

    private void listAllStudents() {
        System.out.println("\n--- All Students (" + students.size() + ") ---");
        if (students.isEmpty()) {
            System.out.println("No students found.");
            return;
        }
        students.forEach(s -> System.out.println(" - " + s));
    }

    /* ---------- Core functionality ---------- */

    public void addStudent(Student s) {
        students.add(s);
        indexStudent(s);
    }

    public List<Student> searchByLastName(String lastName) {
        if (lastName == null) return Collections.emptyList();
        String key = normalize(lastName);
        return lastNameIndex.getOrDefault(key, Collections.emptyList());
    }

    public List<Student> searchByFullName(String fullName) {
        if (fullName == null) return Collections.emptyList();
        String key = normalize(fullName);
        return fullNameIndex.getOrDefault(key, Collections.emptyList());
    }

    public void editStudent(Student s, String newFirst, String newLast, Integer newAge, String newEmail) {
        // remove old indexing
        deindexStudent(s);
        if (newFirst != null) s.setFirstName(newFirst);
        if (newLast != null) s.setLastName(newLast);
        if (newAge != null) s.setAge(newAge);
        if (newEmail != null) s.setEmail(newEmail);
        // reindex with updated data
        indexStudent(s);
    }

    public void removeStudent(Student s) {
        deindexStudent(s);
        students.remove(s);
    }

    /* ---------- Index helpers ---------- */

    private void indexStudent(Student s) {
        // full name index
        String fullKey = normalize(s.getFullName());
        fullNameIndex.computeIfAbsent(fullKey, k -> new ArrayList<>()).add(s);

        // last name index
        String lastKey = normalize(s.getLastName());
        lastNameIndex.computeIfAbsent(lastKey, k -> new ArrayList<>()).add(s);
    }

    private void deindexStudent(Student s) {
        String fullKey = normalize(s.getFullName());
        List<Student> fl = fullNameIndex.get(fullKey);
        if (fl != null) {
            fl.removeIf(st -> st.getId().equals(s.getId()));
            if (fl.isEmpty()) fullNameIndex.remove(fullKey);
        }

        String lastKey = normalize(s.getLastName());
        List<Student> ll = lastNameIndex.get(lastKey);
        if (ll != null) {
            ll.removeIf(st -> st.getId().equals(s.getId()));
            if (ll.isEmpty()) lastNameIndex.remove(lastKey);
        }
    }

    /* ---------- Small interactive edit flow ---------- */

    private void editStudentInteractive(Student s) {
        System.out.println("Leave input blank to keep existing value.");
        System.out.println("Current: " + s);

        String first = prompt("New first name (" + s.getFirstName() + ")");
        String last = prompt("New last name (" + s.getLastName() + ")");
        String ageStr = prompt("New age (" + s.getAge() + ")");
        String email = prompt("New email (" + s.getEmail() + ")");

        Integer newAge = null;
        if (!ageStr.isBlank()) {
            try {
                int a = Integer.parseInt(ageStr.trim());
                if (a < 0 || a > 150) {
                    System.out.println("Invalid age range. Age will remain unchanged.");
                } else {
                    newAge = a;
                }
            } catch (NumberFormatException ex) {
                System.out.println("Invalid age format. Age will remain unchanged.");
            }
        }

        String newFirst = first.isBlank() ? null : first;
        String newLast = last.isBlank() ? null : last;
        String newEmail = email.isBlank() ? null : validateEmailOrNull(email);

        editStudent(s, newFirst, newLast, newAge, newEmail);
        System.out.println("Updated: " + s);
    }

    /* ---------- Utility helpers ---------- */

    private String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    private String prompt(String label) {
        System.out.print(label + ": ");
        return scanner.nextLine();
    }

    private String promptNonEmpty(String label) {
        while (true) {
            String in = prompt(label);
            if (!in.isBlank()) return in.trim();
            System.out.println("Input cannot be empty. Please try again.");
        }
    }

    private int promptInt(String label, int min, int max) {
        while (true) {
            String in = prompt(label);
            try {
                int v = Integer.parseInt(in.trim());
                if (v < min || v > max) {
                    System.out.printf("Value must be between %d and %d. Try again.%n", min, max);
                    continue;
                }
                return v;
            } catch (NumberFormatException ex) {
                System.out.println("Invalid number. Please type an integer.");
            }
        }
    }

    private String promptEmail(String label) {
        while (true) {
            String in = prompt(label);
            if (in.isBlank()) return "";
            String validated = validateEmailOrNull(in);
            if (validated != null) return validated;
            System.out.println("Invalid email format. Please try again or leave blank to skip.");
        }
    }

    private String validateEmailOrNull(String raw) {
        String email = raw.trim();
        // Very simple validation (sufficient for console app). Replace with stronger check if needed.
        if (email.contains("@") && email.contains(".") && !email.contains(" ")) return email;
        return null;
    }
}

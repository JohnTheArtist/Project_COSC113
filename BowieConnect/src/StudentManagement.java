// Project authors: Ange Maxime and Mbemba
import java.util.Scanner;

// Manages the student array and the administrator student menu.
public class StudentManagement {
    private AccessControl access;

    // Shares the permission checks used by the main application.
    public void setAccessControl(AccessControl access) { this.access = access; }

    // The array has 100 spaces; studentCount tracks the spaces in use.
    private Student[] students = new Student[100];
    private int studentCount = 0;
    private StudentFile studentFile = new StudentFile();
    private boolean dataLoaded;

    // Loads stored records after the required related data is available.
    public StudentManagement() {
        int loadedCount = studentFile.loadStudents(students);
        dataLoaded = loadedCount >= 0;
        if (dataLoaded) {
            studentCount = loadedCount;
        }
    }

    // Reports whether startup loading completed successfully.
    public boolean isDataLoaded() {
        return dataLoaded;
    }

    // Repeats this menu and calls the method selected by the user.
    public void runMenu(Scanner input) {
        if (access == null || !access.require(dataLoaded && access.isAdmin())) { return; }
        // Do not overwrite a file that could not be loaded correctly.
        if (!dataLoaded) {
            System.out.println("Correct students.txt before restarting the program.");
            return;
        }
        boolean running = true;

        while (running) {
            System.out.println("\n=== Students ===");
            System.out.println("1. Display all students");
            System.out.println("2. Search student by ID");
            System.out.println("3. Add a student");
            System.out.println("4. Update a student name");
            System.out.println("0. Back to main menu");
            System.out.print("Enter your choice: ");

            // Stop cleanly if console input is closed.
            if (!input.hasNextLine()) {
                break;
            }
            String choice = input.nextLine().trim();

            switch (choice) {
                case "1":
                    displayStudents();
                    break;
                case "2":
                    System.out.print("Enter student ID: ");
                    if (!input.hasNextLine()) {
                        running = false;
                        break;
                    }
                    String id = input.nextLine().trim();
                    Student found = searchStudent(id);
                    if (found == null) {
                        System.out.println("Student not found.");
                    } else {
                        found.displayInfo();
                    }
                    break;
                case "3":
                    addStudent(input);
                    break;
                case "4":
                    updateStudent(input);
                    break;
                case "0":
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Enter 0, 1, 2, 3, or 4.");
            }
        }

    }

    // Displays only the array entries that contain stored objects.
    public void displayStudents() {
        if (studentCount == 0) {
            System.out.println("No students available.");
            return;
        }

        // Visit only the array positions that contain a student.
        for (int i = 0; i < studentCount; i++) {
            students[i].displayInfo();
        }
    }

    // Searches the used array entries; returns null if no match exists.
    public Student searchStudent(String id) {
        for (int i = 0; i < studentCount; i++) {
            if (students[i].getId().equalsIgnoreCase(id)) {
                return students[i];
            }
        }
        return null;
    }

    // Validates a new record, adds it to the array, and saves the change.
    public void addStudent(Scanner input) {
        if (access == null || !access.require(dataLoaded && access.isAdmin())) { return; }
        if (studentCount == students.length) {
            System.out.println("The student array is full.");
            return;
        }
        System.out.print("Enter new student ID: ");
        if (!input.hasNextLine()) {
            return;
        }
        String id = input.nextLine().trim();
        if (!isValidField(id)) {
            System.out.println("ID cannot be empty or contain |.");
            return;
        }
        if (searchStudent(id) != null) {
            System.out.println("That student ID already exists.");
            return;
        }
        System.out.print("Enter student name: ");
        if (!input.hasNextLine()) {
            return;
        }
        String name = input.nextLine().trim();
        if (!isValidField(name)) {
            System.out.println("Name cannot be empty or contain |.");
            return;
        }

        students[studentCount] = new Student(id, name);
        studentCount++;
        if (studentFile.saveStudents(students, studentCount)) {
            System.out.println("Student added and saved.");
        } else {
            // Undo the addition if the file could not be saved.
            studentCount--;
            students[studentCount] = null;
            System.out.println("The student was not added.");
        }
    }

    // Changes the name and restores its old value if saving fails.
    public void updateStudent(Scanner input) {
        if (access == null || !access.require(dataLoaded && access.isAdmin())) { return; }
        System.out.print("Enter student ID to update: ");
        if (!input.hasNextLine()) {
            return;
        }
        Student found = searchStudent(input.nextLine().trim());
        if (found == null) {
            System.out.println("Student not found.");
            return;
        }
        found.displayInfo();
        System.out.print("Enter new student name: ");
        if (!input.hasNextLine()) {
            return;
        }
        String name = input.nextLine().trim();
        if (!isValidField(name)) {
            System.out.println("Name cannot be empty or contain |.");
            return;
        }

        String oldName = found.getName();
        found.setName(name);
        if (studentFile.saveStudents(students, studentCount)) {
            System.out.println("Student updated and saved.");
        } else {
            found.setName(oldName);
            System.out.println("The student name was not changed.");
        }
    }

    // Rejects empty text and the separator used in TXT records.
    private boolean isValidField(String value) {
        return !value.isEmpty() && !value.contains("|");
    }
}

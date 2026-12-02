// Project authors: Ange Maxime and Mbemba
import java.util.Scanner;

// Manages the faculty array and the administrator faculty menu.
public class FacultyManagement {
    private AccessControl access;

    // Shares the permission checks used by the main application.
    public void setAccessControl(AccessControl access) { this.access = access; }

    // The array has 100 spaces; facultyCount tracks the spaces in use.
    private Faculty[] faculty = new Faculty[100];
    private int facultyCount = 0;
    private FacultyFile facultyFile = new FacultyFile();
    private boolean dataLoaded;

    // Loads stored records after the required related data is available.
    public FacultyManagement() {
        int loadedCount = facultyFile.loadFaculty(faculty);
        dataLoaded = loadedCount >= 0;
        if (dataLoaded) {
            facultyCount = loadedCount;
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
            System.out.println("Correct faculty.txt before restarting the program.");
            return;
        }
        boolean running = true;

        while (running) {
            System.out.println("\n=== Faculty ===");
            System.out.println("1. Display all faculty");
            System.out.println("2. Search faculty by ID");
            System.out.println("3. Add a faculty");
            System.out.println("4. Update a faculty name");
            System.out.println("0. Back to main menu");
            System.out.print("Enter your choice: ");

            // Stop cleanly if console input is closed.
            if (!input.hasNextLine()) {
                break;
            }
            String choice = input.nextLine().trim();

            switch (choice) {
                case "1":
                    displayFaculty();
                    break;
                case "2":
                    System.out.print("Enter faculty ID: ");
                    if (!input.hasNextLine()) {
                        running = false;
                        break;
                    }
                    String id = input.nextLine().trim();
                    Faculty found = searchFaculty(id);
                    if (found == null) {
                        System.out.println("Faculty not found.");
                    } else {
                        found.displayInfo();
                    }
                    break;
                case "3":
                    addFaculty(input);
                    break;
                case "4":
                    updateFaculty(input);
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
    public void displayFaculty() {
        if (facultyCount == 0) {
            System.out.println("No faculty available.");
            return;
        }

        // Visit only the array positions that contain a faculty.
        for (int i = 0; i < facultyCount; i++) {
            faculty[i].displayInfo();
        }
    }

    // Searches the used array entries; returns null if no match exists.
    public Faculty searchFaculty(String id) {
        for (int i = 0; i < facultyCount; i++) {
            if (faculty[i].getId().equalsIgnoreCase(id)) {
                return faculty[i];
            }
        }
        return null;
    }

    // Validates a new record, adds it to the array, and saves the change.
    public void addFaculty(Scanner input) {
        if (access == null || !access.require(dataLoaded && access.isAdmin())) { return; }
        if (facultyCount == faculty.length) {
            System.out.println("The faculty array is full.");
            return;
        }
        System.out.print("Enter new faculty ID: ");
        if (!input.hasNextLine()) {
            return;
        }
        String id = input.nextLine().trim();
        if (!isValidField(id)) {
            System.out.println("ID cannot be empty or contain |.");
            return;
        }
        if (searchFaculty(id) != null) {
            System.out.println("That faculty ID already exists.");
            return;
        }
        System.out.print("Enter faculty name: ");
        if (!input.hasNextLine()) {
            return;
        }
        String name = input.nextLine().trim();
        if (!isValidField(name)) {
            System.out.println("Name cannot be empty or contain |.");
            return;
        }

        faculty[facultyCount] = new Faculty(id, name);
        facultyCount++;
        if (facultyFile.saveFaculty(faculty, facultyCount)) {
            System.out.println("Faculty added and saved.");
        } else {
            // Undo the addition if the file could not be saved.
            facultyCount--;
            faculty[facultyCount] = null;
            System.out.println("The faculty was not added.");
        }
    }

    // Changes the name and restores its old value if saving fails.
    public void updateFaculty(Scanner input) {
        if (access == null || !access.require(dataLoaded && access.isAdmin())) { return; }
        System.out.print("Enter faculty ID to update: ");
        if (!input.hasNextLine()) {
            return;
        }
        Faculty found = searchFaculty(input.nextLine().trim());
        if (found == null) {
            System.out.println("Faculty not found.");
            return;
        }
        found.displayInfo();
        System.out.print("Enter new faculty name: ");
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
        if (facultyFile.saveFaculty(faculty, facultyCount)) {
            System.out.println("Faculty updated and saved.");
        } else {
            found.setName(oldName);
            System.out.println("The faculty name was not changed.");
        }
    }

    // Rejects empty text and the separator used in TXT records.
    private boolean isValidField(String value) {
        return !value.isEmpty() && !value.contains("|");
    }
}

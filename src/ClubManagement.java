// Project authors: Ange Maxime and Mbemba
import java.util.Scanner;

// Manages the club array and the administrator club menu.
public class ClubManagement {
    private AccessControl access;

    // Shares the permission checks used by the main application.
    public void setAccessControl(AccessControl access) { this.access = access; }

    // The array has 100 spaces; clubCount tracks the spaces in use.
    private Club[] clubs = new Club[100];
    private int clubCount = 0;
    private ClubFile clubFile = new ClubFile();
    private boolean dataLoaded;

    // Loads stored records after the required related data is available.
    public ClubManagement() {
        int loadedCount = clubFile.loadClubs(clubs);
        dataLoaded = loadedCount >= 0;
        if (dataLoaded) {
            clubCount = loadedCount;
        }
    }

    // Reports whether startup loading completed successfully.
    public boolean isDataLoaded() {
        return dataLoaded;
    }

    // Returns a snapshot of the used array entries for the administrator interface.
    public Club[] getAdminClubs() {
        if (!canEditClubs()) { return new Club[0]; }
        Club[] snapshot = new Club[clubCount];
        for (int i = 0; i < clubCount; i++) {
            snapshot[i] = new Club(clubs[i].getId(), clubs[i].getName());
        }
        return snapshot;
    }

    // Applies the same role check to graphical and console club actions.
    public boolean canEditClubs() {
        return dataLoaded && access != null && access.isAdmin();
    }

    // Repeats this menu and calls the method selected by the user.
    public void runMenu(Scanner input) {
        if (access == null || !access.require(dataLoaded && access.isAdmin())) { return; }
        // Do not overwrite a file that could not be loaded correctly.
        if (!dataLoaded) {
            System.out.println("Correct clubs.txt before restarting the program.");
            return;
        }
        boolean running = true;
        // Hide the last selected action until another action is selected.
        String lastChoice = "";

        while (running) {
            System.out.println("\n=== Clubs ===");
            if (!lastChoice.equals("1")) { System.out.println("1. Display all clubs"); }
            if (!lastChoice.equals("2")) { System.out.println("2. Search club by ID"); }
            if (!lastChoice.equals("3")) { System.out.println("3. Add a club"); }
            if (!lastChoice.equals("4")) { System.out.println("4. Update a club name"); }
            System.out.println("0. Back to main menu");
            System.out.print("Enter your choice: ");

            // Stop cleanly if console input is closed.
            if (!input.hasNextLine()) {
                break;
            }
            String choice = input.nextLine().trim();
            // Keep repeated keyboard commands usable even when their label is hidden.
            if (choice.equals("1") || choice.equals("2") || choice.equals("3") || choice.equals("4")) {
                lastChoice = choice;
            }

            switch (choice) {
                case "1":
                    displayClubs();
                    break;
                case "2":
                    System.out.print("Enter club ID: ");
                    if (!input.hasNextLine()) {
                        running = false;
                        break;
                    }
                    String id = input.nextLine().trim();
                    Club found = searchClub(id);
                    if (found == null) {
                        System.out.println("Club not found.");
                    } else {
                        found.displayInfo();
                    }
                    break;
                case "3":
                    addClub(input);
                    break;
                case "4":
                    updateClub(input);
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
    public void displayClubs() {
        if (clubCount == 0) {
            System.out.println("No clubs available.");
            return;
        }

        // Visit only the array positions that contain a club.
        for (int i = 0; i < clubCount; i++) {
            clubs[i].displayInfo();
        }
    }

    // Searches the used array entries; returns null if no match exists.
    public Club searchClub(String id) {
        for (int i = 0; i < clubCount; i++) {
            if (clubs[i].getId().equalsIgnoreCase(id)) {
                return clubs[i];
            }
        }
        return null;
    }

    // Validates a new record, adds it to the array, and saves the change.
    public void addClub(Scanner input) {
        if (access == null || !access.require(dataLoaded && access.isAdmin())) { return; }
        if (clubCount == clubs.length) {
            System.out.println("The club array is full.");
            return;
        }
        System.out.print("Enter new club ID: ");
        if (!input.hasNextLine()) {
            return;
        }
        String id = input.nextLine().trim();
        if (!isValidField(id)) {
            System.out.println("ID cannot be empty or contain |.");
            return;
        }
        if (searchClub(id) != null) {
            System.out.println("That club ID already exists.");
            return;
        }
        System.out.print("Enter club name: ");
        if (!input.hasNextLine()) {
            return;
        }
        String name = input.nextLine().trim();
        if (!isValidField(name)) {
            System.out.println("Name cannot be empty or contain |.");
            return;
        }

        clubs[clubCount] = new Club(id, name);
        clubCount++;
        if (clubFile.saveClubs(clubs, clubCount)) {
            System.out.println("Club added and saved.");
        } else {
            // Undo the addition if the file could not be saved.
            clubCount--;
            clubs[clubCount] = null;
            System.out.println("The club was not added.");
        }
    }

    // Changes the name and restores its old value if saving fails.
    public void updateClub(Scanner input) {
        if (access == null || !access.require(dataLoaded && access.isAdmin())) { return; }
        System.out.print("Enter club ID to update: ");
        if (!input.hasNextLine()) {
            return;
        }
        Club found = searchClub(input.nextLine().trim());
        if (found == null) {
            System.out.println("Club not found.");
            return;
        }
        found.displayInfo();
        System.out.print("Enter new club name: ");
        if (!input.hasNextLine()) {
            return;
        }
        System.out.println(renameClub(found.getId(), input.nextLine()));
    }

    // Changes the stored club and restores its previous name if the file write fails.
    public String renameClub(String id, String name) {
        if (!canEditClubs()) { return "Access denied."; }
        Club found = searchClub(id);
        if (found == null) { return "Club not found."; }
        name = name.trim();
        if (!isValidField(name)) { return "Name cannot be empty or contain |."; }
        if (name.contains("\n") || name.contains("\r")) { return "Use one line for the club name."; }
        String oldName = found.getName();
        found.setName(name);
        if (clubFile.saveClubs(clubs, clubCount)) {
            return "Club updated and saved.";
        }
        found.setName(oldName);
        return "The club name was not changed.";
    }

    // Rejects empty text and the separator used in TXT records.
    private boolean isValidField(String value) {
        return !value.isEmpty() && !value.contains("|");
    }
}

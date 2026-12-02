// Project authors: Ange Maxime and Mbemba
import java.util.Scanner;

// Manages rooms while preserving the capacity needed by existing reservations.
public class CampusLocationManagement {
    // Fixed-size storage; the count tracks used entries, not total capacity.
    private CampusLocation[] locations = new CampusLocation[100];
    private int count;
    private CampusLocationFile file = new CampusLocationFile();
    private boolean dataLoaded;

    // Loads stored records after the required related data is available.
    public CampusLocationManagement() {
        int loaded = file.load(locations);
        dataLoaded = loaded >= 0;
        if (dataLoaded) { count = loaded; }
    }

    // Reports whether startup loading completed successfully.
    public boolean isDataLoaded() { return dataLoaded; }

    // Searches the used array entries; returns null if no match exists.
    public CampusLocation search(String id) {
        for (int i = 0; i < count; i++) {
            if (locations[i].getId().equalsIgnoreCase(id)) { return locations[i]; }
        }
        return null;
    }

    // Lists all stored campus locations.
    public void display() {
        for (int i = 0; i < count; i++) { locations[i].displayInfo(); }
        System.out.println("Locations: " + count);
    }

    // Reads one input line; returns null when console input ends.
    private String read(Scanner input, String prompt) {
        System.out.print(prompt);
        return input.hasNextLine() ? input.nextLine().trim() : null;
    }

    // Rejects missing text and the separator used in TXT records.
    private boolean valid(String text) { return text != null && !text.isEmpty() && !text.contains("|"); }

    // Repeats this menu and calls the method selected by the user.
    public void runMenu(Scanner input, AccessControl access, MeetingManagement meetings, ActivityManagement activities) {
        if (!access.require(dataLoaded && meetings.isDataLoaded() && activities.isDataLoaded() && access.isAdmin())) { return; }
        while (true) {
            System.out.println("\n=== Campus locations ===\n1. Display locations\n2. Add location\n3. Update location\n0. Back");
            String choice = read(input, "Enter your choice: ");
            if (choice == null || choice.equals("0")) { return; }
            switch (choice) {
                case "1": display(); break;
                case "2": edit(input, false, meetings, activities); break;
                case "3": edit(input, true, meetings, activities); break;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    // Adds or edits a room without invalidating existing reservation capacities.
    private void edit(Scanner input, boolean update, MeetingManagement meetings, ActivityManagement activities) {
        if (!update && count == locations.length) { System.out.println("The location array is full."); return; }
        String id = read(input, "Enter location ID: ");
        if (id == null) { return; }
        if (!valid(id)) { System.out.println("Invalid location ID."); return; }
        CampusLocation location = search(id);
        if (update && location == null) { System.out.println("Location not found."); return; }
        if (!update && location != null) { System.out.println("Duplicate location ID."); return; }
        String name = read(input, "Enter location name: ");
        if (name == null) { return; }
        if (!valid(name)) { System.out.println("Invalid location name."); return; }
        String text = read(input, "Enter room capacity: ");
        if (text == null) { return; }
        int capacity;
        try { capacity = Integer.parseInt(text); }
        catch (NumberFormatException exception) { System.out.println("Capacity must be a positive whole number."); return; }
        if (capacity <= 0 || capacity < meetings.requiredLocationCapacity(id)
                || capacity < activities.requiredLocationCapacity(id)) {
            System.out.println("Capacity must be positive and cover all existing meeting and activity reservations."); return;
        }
        if (update) {
            String oldName = location.getName();
            int oldCapacity = location.getCapacity();
            location.setName(name);
            location.setCapacity(capacity);
            if (file.save(locations, count)) { System.out.println("Location updated and saved."); }
            else {
                location.setName(oldName);
                location.setCapacity(oldCapacity);
                System.out.println("Location was not changed.");
            }
        } else {
            locations[count++] = new CampusLocation(id, name, capacity);
            if (file.save(locations, count)) { System.out.println("Location added and saved."); }
            else { locations[--count] = null; System.out.println("Location was not added."); }
        }
    }
}

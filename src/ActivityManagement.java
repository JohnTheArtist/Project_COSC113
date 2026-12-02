// Project authors: Ange Maxime and Mbemba
import java.util.Scanner;

// Manages club activities and checks room reservations and capacities.
public class ActivityManagement {
    private AccessControl access;

    // Shares the permission checks used by the main application.
    public void setAccessControl(AccessControl access) { this.access = access; }

    // Fixed-size storage; the count tracks used entries, not total capacity.
    private Activity[] activities = new Activity[100];
    private int activityCount = 0;
    private ActivityFile activityFile = new ActivityFile();
    private ClubManagement clubManager;
    private boolean dataLoaded;
    private CampusLocationManagement locations;
    private MeetingManagement meetings;
    private ActivityRegistrationManagement registrations;

    // Connect the managers after all data has been loaded.
    public void connectScheduling(MeetingManagement meetings, ActivityRegistrationManagement registrations) {
        this.meetings = meetings;
        this.registrations = registrations;
    }

    // Checks for overlapping reservations, ignoring the record being edited.
    public boolean hasConflict(String locationId, String date, String start, String end, Activity ignored) {
        for (int i = 0; i < activityCount; i++) {
            if (activities[i] != ignored && activities[i].getLocation().getId().equalsIgnoreCase(locationId)
                    && activities[i].overlaps(date, start, end)) { return true; }
        }
        return false;
    }

    // Finds the largest reserved capacity for this room.
    public int requiredLocationCapacity(String locationId) {
        int required = 0;
        for (int i = 0; i < activityCount; i++) {
            if (activities[i].getLocation().getId().equalsIgnoreCase(locationId)) {
                required = Math.max(required, activities[i].getCapacity());
            }
        }
        return required;
    }

    // Loads stored records after the required related data is available.
    public ActivityManagement(ClubManagement clubManager, CampusLocationManagement locations) {
        this.clubManager = clubManager;
        this.locations = locations;
        if (!clubManager.isDataLoaded() || !locations.isDataLoaded()) {
            System.out.println("Activities require valid club and location data.");
            return;
        }
        int loadedCount = activityFile.loadActivities(activities, clubManager, locations);
        dataLoaded = loadedCount >= 0;
        if (dataLoaded) {
            activityCount = loadedCount;
        }
    }

    // Reports whether startup loading completed successfully.
    public boolean isDataLoaded() { return dataLoaded; }

    // Searches the used array entries; returns null if no match exists.
    public Activity searchActivity(String id) {
        for (int i = 0; i < activityCount; i++) {
            if (activities[i].getId().equalsIgnoreCase(id)) {
                return activities[i];
            }
        }
        return null;
    }

    // Repeats this menu and calls the method selected by the user.
    public void runMenu(Scanner input) {
        if (access == null || !access.require(access.isAdmin() || access.hasRole("OFFICER") || access.hasRole("MENTOR"))) { return; }
        if (!dataLoaded) {
            System.out.println("Correct activity and club data, then restart.");
            return;
        }
        boolean running = true;
        while (running) {
            System.out.println("\n=== Activities ===");
            System.out.println("1. Display all activities");
            System.out.println("2. Search activity by ID");
            if (access.isAdmin() || access.hasRole("OFFICER")) {
                System.out.println("3. Add an activity");
                System.out.println("4. Update activity title, schedule and capacity");
            }
            System.out.println("5. Display activities of a club");
            System.out.println("6. Display upcoming activities");
            System.out.println("7. Display campus locations");
            System.out.println("0. Back to main menu");
            String choice = readField(input, "Enter your choice: ");
            if (choice == null) { break; }
            switch (choice) {
                case "1":
                    if (activityCount == 0) { System.out.println("No activities available."); }
                    for (int i = 0; i < activityCount; i++) {
                        if (access.canReviewClub(activities[i].getClub().getId())) { activities[i].displayInfo(); }
                    }
                    break;
                case "2":
                    String id = readField(input, "Enter activity ID: ");
                    if (id == null) { running = false; break; }
                    Activity found = searchActivity(id);
                    if (found == null) { System.out.println("Activity not found."); }
                    else if (access.require(access.canReviewClub(found.getClub().getId()))) { found.displayInfo(); }
                    break;
                case "3": addActivity(input); break;
                case "4": updateActivity(input); break;
                case "5": displayClubActivities(input); break;
                case "6": displayUpcomingActivities(); break;
                case "7": locations.display(); break;
                case "0": running = false; break;
                default: System.out.println("Invalid choice. Enter a number from 0 to 7.");
            }
        }
    }

    // Return null only when keyboard input has ended.
    private String readField(Scanner input, String prompt) {
        System.out.print(prompt);
        if (!input.hasNextLine()) { return null; }
        return input.nextLine().trim();
    }

    // Rejects empty text and the separator used in TXT records.
    private boolean isValidField(String value) {
        return value != null && !value.isEmpty() && !value.contains("|");
    }

    public void addActivity(Scanner input) { editActivity(input, false); }

    public void updateActivity(Scanner input) { editActivity(input, true); }

    // Validates the schedule and capacity before adding or updating an activity.
    private void editActivity(Scanner input, boolean update) {
        if (access == null || !access.require(dataLoaded && (access.isAdmin() || access.hasRole("OFFICER")))) { return; }
        if (meetings == null || registrations == null || !meetings.isDataLoaded() || !registrations.isDataLoaded()) {
            System.out.println("Valid meeting and registration data is required before changing an activity."); return;
        }
        if (!update && activityCount == activities.length) { System.out.println("The activity array is full."); return; }
        String id = readField(input, "Enter activity ID: ");
        if (id == null) { return; }
        if (!isValidField(id)) { System.out.println("Invalid activity ID."); return; }
        Activity activity = searchActivity(id);
        if (update && activity == null) { System.out.println("Activity not found."); return; }
        if (!update && activity != null) { System.out.println("Duplicate activity ID."); return; }
        Club club;
        if (update) { club = activity.getClub(); }
        else {
            String clubId = readField(input, "Enter organizing club ID: ");
            if (clubId == null) { return; }
            club = clubManager.searchClub(clubId);
            if (club == null) { System.out.println("Club not found."); return; }
        }
        if (!access.require(access.canManageClub(club.getId()))) { return; }
        String title = readField(input, "Enter title: ");
        if (title == null) { return; }
        if (!isValidField(title)) { System.out.println("Invalid title."); return; }
        String date = readField(input, "Enter date (YYYY-MM-DD): ");
        if (date == null) { return; }
        if (!Activity.isValidDate(date)) { System.out.println("Invalid calendar date."); return; }
        String locationId = readField(input, "Enter location ID (see option 7 for locations): ");
        if (locationId == null) { return; }
        CampusLocation location = locations.search(locationId);
        if (location == null) { System.out.println("Location not found."); return; }
        String start = readField(input, "Enter start time (HH:mm): ");
        if (start == null) { return; }
        String end = readField(input, "Enter end time (HH:mm, same day): ");
        if (end == null) { return; }
        if (!Meeting.validTimes(start, end)) {
            System.out.println("Invalid times: end must be after start on the same day."); return;
        }
        // Check both arrays, including reservations belonging to other clubs.
        if (hasConflict(locationId, date, start, end, activity)
                || meetings.hasConflict(locationId, date, start, end, null)) {
            System.out.println("This location is already reserved during that time."); return;
        }
        String capacityText = readField(input, "Enter maximum participants: ");
        if (capacityText == null) { return; }
        int capacity;
        try { capacity = Integer.parseInt(capacityText); }
        catch (NumberFormatException exception) { System.out.println("Capacity must be a positive whole number."); return; }
        if (capacity <= 0) { System.out.println("Capacity must be positive."); return; }
        if (capacity > location.getCapacity() || (update && capacity < registrations.countParticipants(id))) {
            System.out.println("Invalid capacity: check location limit and existing registrations."); return;
        }
        if (!update) {
            activities[activityCount++] = new Activity(id, club, title, date, location, capacity, start, end);
            if (activityFile.saveActivities(activities, activityCount)) { System.out.println("Activity added and saved."); }
            else { activities[--activityCount] = null; System.out.println("The activity was not added."); }
        } else {
            // Preserve the same object: existing registrations refer to this activity.
            String oldTitle = activity.getTitle();
            String oldDate = activity.getDate();
            CampusLocation oldLocation = activity.getLocation();
            int oldCapacity = activity.getCapacity();
            String oldStart = activity.getStartTime();
            String oldEnd = activity.getEndTime();
            activity.updateDetails(title, date, location, capacity, start, end);
            if (activityFile.saveActivities(activities, activityCount)) { System.out.println("Activity updated and saved."); }
            else {
                activity.updateDetails(oldTitle, oldDate, oldLocation, oldCapacity, oldStart, oldEnd);
                System.out.println("Activity changes were cancelled.");
            }
        }
    }

    // Lists the activities organized by the selected club.
    public void displayClubActivities(Scanner input) {
        if (access == null || !access.require(dataLoaded && access.getCurrentUser() != null)) { return; }
        String id = readField(input, "Enter club ID: ");
        if (id == null) { return; }
        Club club = clubManager.searchClub(id);
        if (club == null) { System.out.println("Club not found."); return; }
        if (!access.require(access.canReviewClub(id))) { return; }
        int count = 0;
        for (int i = 0; i < activityCount; i++) {
            if (activities[i].getClub().getId().equalsIgnoreCase(club.getId())) {
                activities[i].displayInfo();
                count++;
            }
        }
        System.out.println("Total activities: " + count);
    }
    // Lists activities dated today or later using the computer date.
    public void displayUpcomingActivities() {
        if (access == null || !access.require(dataLoaded && access.getCurrentUser() != null)) { return; }
        // YYYY-MM-DD has fixed-width fields, so text order matches date order.
        String today = Activity.today();
        int count = 0;
        for (int i = 0; i < activityCount; i++) {
            // This date-based list includes all activities scheduled for today.
            if (activities[i].getDate().compareTo(today) >= 0) {
                activities[i].displayInfo();
                count++;
            }
        }
        System.out.println("Upcoming activities: " + count);
    }
}

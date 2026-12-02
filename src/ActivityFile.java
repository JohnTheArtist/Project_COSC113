// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.BufferedWriter;
import java.io.FileWriter;

// Loads and saves activities in a TXT file.
public class ActivityFile {
    private File file = new File("activities.txt");

    // Reads and validates TXT records before storing objects in the array.
    public int loadActivities(Activity[] activities, ClubManagement clubManager,
                              CampusLocationManagement locations) {
        if (!file.exists()) {
            System.out.println("activities.txt not found. Restore the data file before starting.");
            return -1;
        }
        int count = 0;
        int lineNumber = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\\|", -1);
                lineNumber++;
                if (fields.length != 8) {
                    System.out.println("Expected 8 activity fields (including location ID and times) on line " + lineNumber);
                    return -1;
                }
                for (int i = 0; i < fields.length; i++) {
                    fields[i] = fields[i].trim();
                    if (fields[i].isEmpty()) {
                        System.out.println("Empty activity field on line " + lineNumber);
                        return -1;
                    }
                }
                Club club = clubManager.searchClub(fields[1]);
                CampusLocation location = locations.search(fields[4]);
                int capacity = Integer.parseInt(fields[5]);
                if (club == null || location == null || !Activity.isValidDate(fields[3]) || capacity <= 0
                        || capacity > location.getCapacity() || !Meeting.validTimes(fields[6], fields[7])) {
                    System.out.println("Invalid club, location, date, times or capacity on activity line " + lineNumber);
                    return -1;
                }
                for (int i = 0; i < count; i++) {
                    if (activities[i].getId().equalsIgnoreCase(fields[0])) {
                        System.out.println("Duplicate activity ID on line " + lineNumber);
                        return -1;
                    }
                }
                for (int i = 0; i < count; i++) {
                    if (activities[i].getLocation() == location
                            && activities[i].overlaps(fields[3], fields[6], fields[7])) {
                        System.out.println("Overlapping activity reservations on line " + lineNumber);
                        return -1;
                    }
                }
                if (count == activities.length) {
                    System.out.println("The activities file exceeds the array capacity.");
                    return -1;
                }
                activities[count] = new Activity(fields[0], club, fields[2], fields[3], location, capacity, fields[6], fields[7]);
                count++;
            }
            return count;
        } catch (IOException | NumberFormatException exception) {
            System.out.println("Could not load activities.txt near line " + lineNumber + ": " + exception.getMessage());
            return -1;
        }
    }

    // Rewrites the TXT file with the used array entries, using the class File I/O pattern.
    public boolean saveActivities(Activity[] activities, int count) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("activities.txt"))) {
            for (int i = 0; i < count; i++) {
                Activity activity = activities[i];
                writer.write(activity.getId() + "|" + activity.getClub().getId() + "|"
                        + activity.getTitle() + "|" + activity.getDate() + "|"
                        + activity.getLocation().getId() + "|" + activity.getCapacity()
                        + "|" + activity.getStartTime() + "|" + activity.getEndTime());
                writer.newLine();
            }
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save activities.txt: " + exception.getMessage());
            return false;
        }
    }
}

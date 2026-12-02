// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Scanner;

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
        try (Scanner reader = new Scanner(file, "UTF-8")) {
            while (reader.hasNextLine()) {
                String[] fields = reader.nextLine().split("\\|", -1);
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
            if (reader.ioException() != null) {
                throw reader.ioException();
            }
            return count;
        } catch (IOException | NumberFormatException exception) {
            System.out.println("Could not load activities.txt near line " + lineNumber + ": " + exception.getMessage());
            return -1;
        }
    }

    // Writes used array entries to a temporary file before replacing the saved file.
    public boolean saveActivities(Activity[] activities, int count) {
        File temporaryFile = new File("activities.txt.tmp");
        try {
            try (PrintWriter writer = new PrintWriter(temporaryFile, "UTF-8")) {
                for (int i = 0; i < count; i++) {
                    Activity activity = activities[i];
                    writer.println(activity.getId() + "|" + activity.getClub().getId() + "|"
                            + activity.getTitle() + "|" + activity.getDate() + "|"
                            + activity.getLocation().getId() + "|" + activity.getCapacity()
                            + "|" + activity.getStartTime() + "|" + activity.getEndTime());
                }
                if (writer.checkError()) {
                    throw new IOException("Error while writing activities.");
                }
            }
            Files.move(temporaryFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save activities.txt: " + exception.getMessage());
            return false;
        }
    }
}

// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Scanner;

// Loads and saves meetings and their reports in a TXT file.
public class MeetingFile {
    // Reads and validates TXT records before storing objects in the array.
    public int load(Meeting[] meetings, ClubManagement clubs, CampusLocationManagement locations) {
        int count = 0;
        try (Scanner reader = new Scanner(new File("meetings.txt"), "UTF-8")) {
            while (reader.hasNextLine()) {
                String[] fields = reader.nextLine().split("\\|", -1);
                if (fields.length != 11 || count == meetings.length) {
                    throw new IOException("Invalid meeting record or array capacity exceeded.");
                }
                for (int i = 0; i < fields.length; i++) { fields[i] = fields[i].trim(); }
                Club club = clubs.searchClub(fields[1]);
                CampusLocation location = locations.search(fields[2]);
                int capacity = Integer.parseInt(fields[6]);
                if (fields[0].isEmpty() || club == null || location == null || !Activity.isValidDate(fields[3])
                        || !Meeting.validTimes(fields[4], fields[5]) || capacity <= 0
                        || capacity > location.getCapacity() || fields[7].isEmpty()) {
                    throw new IOException("Invalid meeting fields, references or capacity.");
                }
                // A report is either absent or contains all three requested sections.
                boolean emptyReport = fields[8].isEmpty() && fields[9].isEmpty() && fields[10].isEmpty();
                if (!emptyReport && (fields[8].isEmpty() || fields[9].isEmpty() || fields[10].isEmpty())) {
                    throw new IOException("Incomplete meeting report.");
                }
                for (int i = 0; i < count; i++) {
                    if (meetings[i].getId().equalsIgnoreCase(fields[0])) { throw new IOException("Duplicate meeting ID."); }
                    if (meetings[i].getLocation() == location && meetings[i].overlaps(fields[3], fields[4], fields[5])) {
                        throw new IOException("Overlapping room reservations.");
                    }
                }
                meetings[count++] = new Meeting(fields[0], club, location, fields[3], fields[4], fields[5],
                        capacity, fields[7], fields[8], fields[9], fields[10]);
            }
            if (reader.ioException() != null) { throw reader.ioException(); }
            return count;
        } catch (IOException | NumberFormatException exception) {
            System.out.println("Could not load meetings.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Writes used array entries to a temporary file before replacing the saved file.
    public boolean save(Meeting[] meetings, int count) {
        File temporary = new File("meetings.txt.tmp");
        try {
            try (PrintWriter writer = new PrintWriter(temporary, "UTF-8")) {
                for (int i = 0; i < count; i++) {
                    Meeting meeting = meetings[i];
                    writer.println(meeting.getId() + "|" + meeting.getClub().getId() + "|"
                            + meeting.getLocation().getId() + "|" + meeting.getDate() + "|" + meeting.getStartTime()
                            + "|" + meeting.getEndTime() + "|" + meeting.getCapacity() + "|" + meeting.getAgenda()
                            + "|" + meeting.getSummary() + "|" + meeting.getDecisions() + "|" + meeting.getActionItems());
                }
                if (writer.checkError()) { throw new IOException("Writing meetings failed."); }
            }
            Files.move(temporary.toPath(), new File("meetings.txt").toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save meetings.txt: " + exception.getMessage());
            return false;
        }
    }
}

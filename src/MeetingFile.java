// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.BufferedWriter;
import java.io.FileWriter;

// Loads and saves meetings and their reports in a TXT file.
public class MeetingFile {
    // Reads and validates TXT records before storing objects in the array.
    public int load(Meeting[] meetings, ClubManagement clubs, CampusLocationManagement locations) {
        int count = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(new File("meetings.txt")))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\\|", -1);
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
            return count;
        } catch (IOException | NumberFormatException exception) {
            System.out.println("Could not load meetings.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Rewrites the TXT file with the used array entries, using the class File I/O pattern.
    public boolean save(Meeting[] meetings, int count) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("meetings.txt"))) {
            for (int i = 0; i < count; i++) {
                Meeting meeting = meetings[i];
                writer.write(meeting.getId() + "|" + meeting.getClub().getId() + "|"
                        + meeting.getLocation().getId() + "|" + meeting.getDate() + "|" + meeting.getStartTime()
                        + "|" + meeting.getEndTime() + "|" + meeting.getCapacity() + "|" + meeting.getAgenda()
                        + "|" + meeting.getSummary() + "|" + meeting.getDecisions() + "|" + meeting.getActionItems());
                writer.newLine();
            }
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save meetings.txt: " + exception.getMessage());
            return false;
        }
    }
}

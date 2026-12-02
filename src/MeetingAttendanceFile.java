// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.BufferedWriter;
import java.io.FileWriter;

// Loads and saves meeting attendance in a TXT file.
public class MeetingAttendanceFile {
    // Reads and validates TXT records before storing objects in the array.
    public int load(MeetingAttendance[] attendance, Meeting[] meetings, int meetingCount, StudentManagement students) {
        int count = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(new File("meeting_attendance.txt")))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\\|", -1);
                if (fields.length != 3 || count == attendance.length) {
                    throw new IOException("Invalid attendance record or array capacity exceeded.");
                }
                Meeting meeting = null;
                for (int i = 0; i < meetingCount; i++) {
                    if (meetings[i].getId().equalsIgnoreCase(fields[0].trim())) { meeting = meetings[i]; break; }
                }
                Student student = students.searchStudent(fields[1].trim());
                String status = fields[2].trim();
                if (meeting == null || student == null || !MeetingAttendance.validStatus(status)) {
                    throw new IOException("Invalid meeting, student or attendance status.");
                }
                int present = status.equals("PRESENT") ? 1 : 0;
                for (int i = 0; i < count; i++) {
                    if (attendance[i].getMeeting() == meeting) {
                        if (attendance[i].getStudent() == student) { throw new IOException("Duplicate meeting attendance."); }
                        if (attendance[i].getStatus().equals("PRESENT")) { present++; }
                    }
                }
                if (present > meeting.getCapacity()) { throw new IOException("Meeting capacity exceeded."); }
                // Historical attendance remains valid after a member leaves the club.
                attendance[count++] = new MeetingAttendance(meeting, student, status);
            }
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load meeting_attendance.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Rewrites the TXT file with the used array entries, using the class File I/O pattern.
    public boolean save(MeetingAttendance[] attendance, int count) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("meeting_attendance.txt"))) {
            for (int i = 0; i < count; i++) {
                writer.write(attendance[i].getMeeting().getId() + "|"
                        + attendance[i].getStudent().getId() + "|" + attendance[i].getStatus());
                writer.newLine();
            }
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save meeting_attendance.txt: " + exception.getMessage());
            return false;
        }
    }
}

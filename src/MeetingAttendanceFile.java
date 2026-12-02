// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Scanner;

// Loads and saves meeting attendance in a TXT file.
public class MeetingAttendanceFile {
    // Reads and validates TXT records before storing objects in the array.
    public int load(MeetingAttendance[] attendance, Meeting[] meetings, int meetingCount, StudentManagement students) {
        int count = 0;
        try (Scanner reader = new Scanner(new File("meeting_attendance.txt"), "UTF-8")) {
            while (reader.hasNextLine()) {
                String[] fields = reader.nextLine().split("\\|", -1);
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
            if (reader.ioException() != null) { throw reader.ioException(); }
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load meeting_attendance.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Writes used array entries to a temporary file before replacing the saved file.
    public boolean save(MeetingAttendance[] attendance, int count) {
        File temporary = new File("meeting_attendance.txt.tmp");
        try {
            try (PrintWriter writer = new PrintWriter(temporary, "UTF-8")) {
                for (int i = 0; i < count; i++) {
                    writer.println(attendance[i].getMeeting().getId() + "|"
                            + attendance[i].getStudent().getId() + "|" + attendance[i].getStatus());
                }
                if (writer.checkError()) { throw new IOException("Writing meeting attendance failed."); }
            }
            Files.move(temporary.toPath(), new File("meeting_attendance.txt").toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save meeting_attendance.txt: " + exception.getMessage());
            return false;
        }
    }
}

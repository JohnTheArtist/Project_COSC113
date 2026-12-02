// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Scanner;

// Loads and saves mentor feedback in a TXT file.
public class MentorFeedbackFile {
    // Reads and validates TXT records before storing objects in the array.
    public int load(MentorFeedback[] feedback, ClubManagement clubs, FacultyManagement faculty) {
        int count = 0;
        try (Scanner reader = new Scanner(new File("mentor_feedback.txt"), "UTF-8")) {
            while (reader.hasNextLine()) {
                String[] fields = reader.nextLine().split("\\|", -1);
                if (fields.length != 5 || count == feedback.length) {
                    throw new IOException("Invalid feedback record or array capacity exceeded.");
                }
                for (int i = 0; i < fields.length; i++) {
                    fields[i] = fields[i].trim();
                    if (fields[i].isEmpty()) { throw new IOException("Empty feedback field."); }
                }
                Club club = clubs.searchClub(fields[1]);
                Faculty author = faculty.searchFaculty(fields[2]);
                if (club == null || author == null || !Activity.isValidDate(fields[3])) {
                    throw new IOException("Unknown club, author or invalid feedback date.");
                }
                for (int i = 0; i < count; i++) {
                    if (feedback[i].getId().equalsIgnoreCase(fields[0])) { throw new IOException("Duplicate feedback ID."); }
                }
                // Keep historical feedback even when the author's club assignment changes.
                feedback[count++] = new MentorFeedback(fields[0], club, author, fields[3], fields[4]);
            }
            if (reader.ioException() != null) { throw reader.ioException(); }
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load mentor_feedback.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Writes used array entries to a temporary file before replacing the saved file.
    public boolean save(MentorFeedback[] feedback, int count) {
        File temporary = new File("mentor_feedback.txt.tmp");
        try {
            try (PrintWriter writer = new PrintWriter(temporary, "UTF-8")) {
                for (int i = 0; i < count; i++) {
                    MentorFeedback item = feedback[i];
                    writer.println(item.getId() + "|" + item.getClub().getId() + "|" + item.getAuthor().getId()
                            + "|" + item.getDate() + "|" + item.getComment());
                }
                if (writer.checkError()) { throw new IOException("Writing mentor feedback failed."); }
            }
            Files.move(temporary.toPath(), new File("mentor_feedback.txt").toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save mentor_feedback.txt: " + exception.getMessage());
            return false;
        }
    }
}

// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.BufferedWriter;
import java.io.FileWriter;

// Loads and saves mentor feedback in a TXT file.
public class MentorFeedbackFile {
    // Reads and validates TXT records before storing objects in the array.
    public int load(MentorFeedback[] feedback, ClubManagement clubs, FacultyManagement faculty) {
        int count = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(new File("mentor_feedback.txt")))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\\|", -1);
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
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load mentor_feedback.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Rewrites the TXT file with the used array entries, using the class File I/O pattern.
    public boolean save(MentorFeedback[] feedback, int count) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("mentor_feedback.txt"))) {
            for (int i = 0; i < count; i++) {
                MentorFeedback item = feedback[i];
                writer.write(item.getId() + "|" + item.getClub().getId() + "|" + item.getAuthor().getId()
                        + "|" + item.getDate() + "|" + item.getComment());
                writer.newLine();
            }
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save mentor_feedback.txt: " + exception.getMessage());
            return false;
        }
    }
}

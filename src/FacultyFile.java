// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.BufferedWriter;
import java.io.FileWriter;

// Loads and saves faculty members in a TXT file.
public class FacultyFile {
    private File file = new File("faculty.txt");

    // Return the number of loaded faculty, or -1 if loading failed.
    public int loadFaculty(Faculty[] faculty) {
        if (!file.exists()) {
            System.out.println("faculty.txt not found. Restore the data file before starting.");
            return -1;
        }

        int count = 0;
        int lineNumber = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                // Keep empty fields so incomplete records can be detected.
                String[] fields = line.split("\\|", -1);
                if (fields.length != 2 || fields[0].trim().isEmpty()
                        || fields[1].trim().isEmpty()) {
                    System.out.println("Invalid faculty record on line " + lineNumber);
                    return -1;
                }
                String id = fields[0].trim();
                String name = fields[1].trim();
                for (int i = 0; i < count; i++) {
                    if (faculty[i].getId().equalsIgnoreCase(id)) {
                        System.out.println("Duplicate faculty ID on line " + lineNumber);
                        return -1;
                    }
                }
                if (count == faculty.length) {
                    System.out.println("Too many faculty in faculty.txt. Maximum: " + faculty.length);
                    return -1;
                }
                faculty[count] = new Faculty(id, name);
                count++;
            }
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load faculty.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Rewrites the TXT file with the used array entries, using the class File I/O pattern.
    public boolean saveFaculty(Faculty[] faculty, int count) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("faculty.txt"))) {
            for (int i = 0; i < count; i++) {
                writer.write(faculty[i].getId() + "|" + faculty[i].getName());
                writer.newLine();
            }
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save faculty.txt: " + exception.getMessage());
            return false;
        }
    }
}

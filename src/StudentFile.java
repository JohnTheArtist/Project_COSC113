// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.BufferedWriter;
import java.io.FileWriter;

// Loads and saves students in a TXT file.
public class StudentFile {
    private File file = new File("students.txt");

    // Return the number of loaded students, or -1 if loading failed.
    public int loadStudents(Student[] students) {
        if (!file.exists()) {
            System.out.println("students.txt not found. Restore the data file before starting.");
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
                    System.out.println("Invalid student record on line " + lineNumber);
                    return -1;
                }
                String id = fields[0].trim();
                String name = fields[1].trim();
                for (int i = 0; i < count; i++) {
                    if (students[i].getId().equalsIgnoreCase(id)) {
                        System.out.println("Duplicate student ID on line " + lineNumber);
                        return -1;
                    }
                }
                if (count == students.length) {
                    System.out.println("Too many students in students.txt. Maximum: " + students.length);
                    return -1;
                }
                students[count] = new Student(id, name);
                count++;
            }
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load students.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Rewrites the TXT file with the used array entries, using the class File I/O pattern.
    public boolean saveStudents(Student[] students, int count) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("students.txt"))) {
            for (int i = 0; i < count; i++) {
                writer.write(students[i].getId() + "|" + students[i].getName());
                writer.newLine();
            }
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save students.txt: " + exception.getMessage());
            return false;
        }
    }
}

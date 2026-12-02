// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Scanner;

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
        try (Scanner reader = new Scanner(file, "UTF-8")) {
            while (reader.hasNextLine()) {
                String line = reader.nextLine();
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
            if (reader.ioException() != null) {
                throw reader.ioException();
            }
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load students.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Writes used array entries to a temporary file before replacing the saved file.
    public boolean saveStudents(Student[] students, int count) {
        // Write a temporary file before replacing the saved records.
        File temporaryFile = new File("students.txt.tmp");
        try {
            try (PrintWriter writer = new PrintWriter(temporaryFile, "UTF-8")) {
                for (int i = 0; i < count; i++) {
                    writer.println(students[i].getId() + "|" + students[i].getName());
                }
                if (writer.checkError()) {
                    throw new IOException("Error while writing student records.");
                }
            }
            Files.move(temporaryFile.toPath(), file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save students.txt: " + exception.getMessage());
            return false;
        }
    }
}

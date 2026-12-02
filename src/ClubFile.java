// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Scanner;

// Loads and saves clubs in a TXT file.
public class ClubFile {
    private File file = new File("clubs.txt");

    // Return the number of loaded clubs, or -1 if loading failed.
    public int loadClubs(Club[] clubs) {
        if (!file.exists()) {
            System.out.println("clubs.txt not found. Restore the data file before starting.");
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
                    System.out.println("Invalid club record on line " + lineNumber);
                    return -1;
                }
                String id = fields[0].trim();
                String name = fields[1].trim();
                for (int i = 0; i < count; i++) {
                    if (clubs[i].getId().equalsIgnoreCase(id)) {
                        System.out.println("Duplicate club ID on line " + lineNumber);
                        return -1;
                    }
                }
                if (count == clubs.length) {
                    System.out.println("Too many clubs in clubs.txt. Maximum: " + clubs.length);
                    return -1;
                }
                clubs[count] = new Club(id, name);
                count++;
            }
            if (reader.ioException() != null) {
                throw reader.ioException();
            }
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load clubs.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Writes used array entries to a temporary file before replacing the saved file.
    public boolean saveClubs(Club[] clubs, int count) {
        // Write a temporary file before replacing the saved records.
        File temporaryFile = new File("clubs.txt.tmp");
        try {
            try (PrintWriter writer = new PrintWriter(temporaryFile, "UTF-8")) {
                for (int i = 0; i < count; i++) {
                    writer.println(clubs[i].getId() + "|" + clubs[i].getName());
                }
                if (writer.checkError()) {
                    throw new IOException("Error while writing club records.");
                }
            }
            Files.move(temporaryFile.toPath(), file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save clubs.txt: " + exception.getMessage());
            return false;
        }
    }
}

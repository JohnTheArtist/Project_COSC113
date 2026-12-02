// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Scanner;

// Loads and saves club memberships in a TXT file.
public class MembershipFile {
    private File file = new File("memberships.txt");

    // Reads and validates TXT records before storing objects in the array.
    public int loadMemberships(Membership[] memberships,
                               StudentManagement studentManager,
                               ClubManagement clubManager) {
        if (!file.exists()) {
            System.out.println("memberships.txt not found. Restore the data file before starting.");
            return -1;
        }

        int count = 0;
        int lineNumber = 0;
        try (Scanner reader = new Scanner(file, "UTF-8")) {
            while (reader.hasNextLine()) {
                String[] fields = reader.nextLine().split("\\|", -1);
                lineNumber++;
                if (fields.length != 2 || fields[0].trim().isEmpty()
                        || fields[1].trim().isEmpty()) {
                    System.out.println("Invalid membership record on line " + lineNumber);
                    return -1;
                }

                // Reuse the objects already loaded from students.txt and clubs.txt.
                Student student = studentManager.searchStudent(fields[0].trim());
                Club club = clubManager.searchClub(fields[1].trim());
                if (student == null || club == null) {
                    System.out.println("Unknown student or club on membership line " + lineNumber);
                    return -1;
                }
                for (int i = 0; i < count; i++) {
                    if (memberships[i].getStudent().getId().equalsIgnoreCase(student.getId())
                            && memberships[i].getClub().getId().equalsIgnoreCase(club.getId())) {
                        System.out.println("Duplicate membership on line " + lineNumber);
                        return -1;
                    }
                }
                if (count == memberships.length) {
                    System.out.println("Too many memberships. Maximum: " + memberships.length);
                    return -1;
                }
                memberships[count] = new Membership(student, club);
                count++;
            }
            if (reader.ioException() != null) {
                throw reader.ioException();
            }
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load memberships.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Writes used array entries to a temporary file before replacing the saved file.
    public boolean saveMemberships(Membership[] memberships, int count) {
        File temporaryFile = new File("memberships.txt.tmp");
        try {
            try (PrintWriter writer = new PrintWriter(temporaryFile, "UTF-8")) {
                for (int i = 0; i < count; i++) {
                    writer.println(memberships[i].getStudent().getId() + "|"
                            + memberships[i].getClub().getId());
                }
                if (writer.checkError()) {
                    throw new IOException("Error while writing membership records.");
                }
            }
            Files.move(temporaryFile.toPath(), file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save memberships.txt: " + exception.getMessage());
            return false;
        }
    }
}

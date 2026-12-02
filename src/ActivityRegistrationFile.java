// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Scanner;

// Loads and saves activity registrations in a TXT file.
public class ActivityRegistrationFile {
    private File file = new File("activity_registrations.txt");

    // Reads and validates TXT records before storing objects in the array.
    public int loadRegistrations(ActivityRegistration[] registrations,
                                 StudentManagement studentManager, ActivityManagement activityManager) {
        if (!file.exists()) {
            System.out.println("activity_registrations.txt not found. Restore the data file before starting.");
            return -1;
        }
        int count = 0;
        int lineNumber = 0;
        try (Scanner reader = new Scanner(file, "UTF-8")) {
            while (reader.hasNextLine()) {
                String[] fields = reader.nextLine().split("\\|", -1);
                lineNumber++;
                if (fields.length != 3) {
                    System.out.println("Invalid registration record on line " + lineNumber);
                    return -1;
                }
                Student student = studentManager.searchStudent(fields[0].trim());
                Activity activity = activityManager.searchActivity(fields[1].trim());
                String status = fields[2].trim();
                if (student == null || activity == null || !ActivityRegistration.isValidStatus(status)) {
                    System.out.println("Invalid student, activity or attendance status on line " + lineNumber);
                    return -1;
                }
                int participants = 0;
                for (int i = 0; i < count; i++) {
                    if (registrations[i].getActivity().getId().equalsIgnoreCase(activity.getId())) {
                        participants++;
                        if (registrations[i].getStudent().getId().equalsIgnoreCase(student.getId())) {
                            System.out.println("Duplicate activity registration on line " + lineNumber);
                            return -1;
                        }
                    }
                }
                if (participants >= activity.getCapacity() || count == registrations.length) {
                    System.out.println("Registration capacity exceeded on line " + lineNumber);
                    return -1;
                }
                registrations[count] = new ActivityRegistration(student, activity, status);
                count++;
            }
            if (reader.ioException() != null) { throw reader.ioException(); }
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load activity registrations: " + exception.getMessage());
            return -1;
        }
    }

    // Writes used array entries to a temporary file before replacing the saved file.
    public boolean saveRegistrations(ActivityRegistration[] registrations, int count) {
        File temporaryFile = new File("activity_registrations.txt.tmp");
        try {
            try (PrintWriter writer = new PrintWriter(temporaryFile, "UTF-8")) {
                for (int i = 0; i < count; i++) {
                    ActivityRegistration registration = registrations[i];
                    writer.println(registration.getStudent().getId() + "|"
                            + registration.getActivity().getId() + "|" + registration.getStatus());
                }
                if (writer.checkError()) { throw new IOException("Error while writing registrations."); }
            }
            Files.move(temporaryFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save activity registrations: " + exception.getMessage());
            return false;
        }
    }
}

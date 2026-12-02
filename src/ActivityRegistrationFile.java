// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.BufferedWriter;
import java.io.FileWriter;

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
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\\|", -1);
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
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load activity registrations: " + exception.getMessage());
            return -1;
        }
    }

    // Rewrites the TXT file with the used array entries, using the class File I/O pattern.
    public boolean saveRegistrations(ActivityRegistration[] registrations, int count) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("activity_registrations.txt"))) {
            for (int i = 0; i < count; i++) {
                ActivityRegistration registration = registrations[i];
                writer.write(registration.getStudent().getId() + "|"
                        + registration.getActivity().getId() + "|" + registration.getStatus());
                writer.newLine();
            }
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save activity registrations: " + exception.getMessage());
            return false;
        }
    }
}

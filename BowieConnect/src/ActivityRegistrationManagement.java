// Project authors: Ange Maxime and Mbemba
import java.util.Scanner;

// Manages event registration, attendance, and participation reports.
public class ActivityRegistrationManagement {
    private AccessControl access;

    // Shares the permission checks used by the main application.
    public void setAccessControl(AccessControl access) { this.access = access; }

    // Fixed-size storage; the count tracks used entries, not total capacity.
    private ActivityRegistration[] registrations = new ActivityRegistration[1000];
    private int registrationCount = 0;
    private ActivityRegistrationFile registrationFile = new ActivityRegistrationFile();
    private StudentManagement studentManager;
    private ActivityManagement activityManager;
    private boolean dataLoaded;

    // Loads stored records after the required related data is available.
    public ActivityRegistrationManagement(StudentManagement studentManager, ActivityManagement activityManager) {
        this.studentManager = studentManager;
        this.activityManager = activityManager;
        if (!studentManager.isDataLoaded() || !activityManager.isDataLoaded()) {
            System.out.println("Activity registrations require valid student and activity data.");
            return;
        }
        int loadedCount = registrationFile.loadRegistrations(registrations, studentManager, activityManager);
        dataLoaded = loadedCount >= 0;
        if (dataLoaded) { registrationCount = loadedCount; }
    }

    // Reports whether startup loading completed successfully.
    public boolean isDataLoaded() { return dataLoaded; }

    // Repeats this menu and calls the method selected by the user.
    public void runMenu(Scanner input) {
        if (access == null || !access.require(dataLoaded && access.getCurrentUser() != null)) { return; }
        if (!dataLoaded) {
            System.out.println("Correct registration, student and activity data, then restart.");
            return;
        }
        boolean running = true;
        while (running) {
            System.out.println("\n=== Activity registrations and attendance ===");
            if (!access.hasRole("MENTOR")) {
                System.out.println("1. Register for an activity");
                System.out.println("5. Cancel a registration without attendance");
            }
            if (access.isAdmin() || access.hasRole("OFFICER")) {
                System.out.println("2. Record or correct attendance");
            }
            if (!access.hasRole("MEMBER")) {
                System.out.println("3. Display activity report and participants");
            }
            if (!access.hasRole("MENTOR")) {
                System.out.println("4. Display own activities (admin: choose student)");
            }
            System.out.println("0. Back to main menu");
            String choice = readField(input, "Enter your choice: ");
            if (choice == null) { break; }
            switch (choice) {
                case "1": addRegistration(input); break;
                case "2": recordAttendance(input); break;
                case "3": displayReport(input); break;
                case "4": displayStudentActivities(input); break;
                case "5": cancelRegistration(input); break;
                case "0": running = false; break;
                default: System.out.println("Invalid choice. Enter a number from 0 to 5.");
            }
        }
    }

    // Reads one input line; returns null when console input ends.
    private String readField(Scanner input, String prompt) {
        System.out.print(prompt);
        if (!input.hasNextLine()) { return null; }
        return input.nextLine().trim();
    }

    // Finds a student/activity pair; returns -1 when no registration exists.
    private int findRegistration(String studentId, String activityId) {
        for (int i = 0; i < registrationCount; i++) {
            if (registrations[i].getStudent().getId().equalsIgnoreCase(studentId)
                    && registrations[i].getActivity().getId().equalsIgnoreCase(activityId)) {
                return i;
            }
        }
        return -1;
    }

    // Counts registrations for one activity to check remaining places.
    public int countParticipants(String activityId) {
        int count = 0;
        for (int i = 0; i < registrationCount; i++) {
            if (registrations[i].getActivity().getId().equalsIgnoreCase(activityId)) { count++; }
        }
        return count;
    }

    // Checks identity, duplicate registration, and available places before saving.
    public void addRegistration(Scanner input) {
        if (access == null || !access.require(!access.hasRole("MENTOR"))) { return; }
        if (access == null || !access.require(dataLoaded && access.getCurrentUser() != null)) { return; }
        if (registrationCount == registrations.length) {
            System.out.println("The registration array is full.");
            return;
        }
        String studentId = access.hasRole("MEMBER") ? access.getCurrentUser().getPersonId()
                : readField(input, "Enter student ID: ");
        if (studentId == null) { return; }
        Student student = studentManager.searchStudent(studentId);
        if (student == null) { System.out.println("Student not found."); return; }
        String activityId = readField(input, "Enter activity ID: ");
        if (activityId == null) { return; }
        Activity activity = activityManager.searchActivity(activityId);
        if (activity == null) { System.out.println("Activity not found."); return; }
        if (!access.require(access.canManageClub(activity.getClub().getId()) || access.isOwnStudent(studentId))) { return; }
        if (findRegistration(studentId, activityId) >= 0) {
            System.out.println("This student is already registered for this activity.");
            return;
        }
        if (countParticipants(activityId) >= activity.getCapacity()) {
            System.out.println("This activity is full.");
            return;
        }
        // Registration does not mean the student attended the activity.
        registrations[registrationCount] = new ActivityRegistration(student, activity, "REGISTERED");
        registrationCount++;
        if (registrationFile.saveRegistrations(registrations, registrationCount)) {
            System.out.println("Activity registration added and saved.");
        } else {
            registrationCount--;
            registrations[registrationCount] = null;
            System.out.println("The activity registration was not added.");
        }
    }

    // Checks authorization before saving a student attendance status.
    public void recordAttendance(Scanner input) {
        if (access == null || !access.require(access.isAdmin() || access.hasRole("OFFICER"))) { return; }
        if (access == null || !access.require(dataLoaded && access.getCurrentUser() != null)) { return; }
        String studentId = access.hasRole("MEMBER") ? access.getCurrentUser().getPersonId()
                : readField(input, "Enter student ID: ");
        if (studentId == null) { return; }
        String activityId = readField(input, "Enter activity ID: ");
        if (activityId == null) { return; }
        int index = findRegistration(studentId, activityId);
        if (index < 0) { System.out.println("Registration not found. Register the student first."); return; }
        if (!access.require(access.canManageClub(registrations[index].getActivity().getClub().getId()))) { return; }
        String choice = readField(input, "1. Present | 2. Absent | 0. Clear attendance: ");
        if (choice == null) { return; }
        String status;
        switch (choice) {
            case "1": status = "PRESENT"; break;
            case "2": status = "ABSENT"; break;
            case "0": status = "REGISTERED"; break;
            default: System.out.println("Invalid attendance choice."); return;
        }
        String oldStatus = registrations[index].getStatus();
        registrations[index].setStatus(status);
        if (registrationFile.saveRegistrations(registrations, registrationCount)) {
            System.out.println("Attendance saved: " + status);
        } else {
            registrations[index].setStatus(oldStatus);
            System.out.println("Attendance was not changed.");
        }
    }

    // Calculates participation totals, attendance, and available places.
    public void displayReport(Scanner input) {
        if (access == null || !access.require(!access.hasRole("MEMBER"))) { return; }
        if (access == null || !access.require(dataLoaded && access.getCurrentUser() != null)) { return; }
        String id = readField(input, "Enter activity ID: ");
        if (id == null) { return; }
        Activity activity = activityManager.searchActivity(id);
        if (activity == null) { System.out.println("Activity not found."); return; }
        if (!access.require(access.canReviewClub(activity.getClub().getId()))) { return; }
        activity.displayInfo();
        int total = 0;
        int present = 0;
        int absent = 0;
        for (int i = 0; i < registrationCount; i++) {
            ActivityRegistration registration = registrations[i];
            if (registration.getActivity().getId().equalsIgnoreCase(id)) {
                total++;
                if (registration.getStatus().equals("PRESENT")) { present++; }
                if (registration.getStatus().equals("ABSENT")) { absent++; }
                System.out.println(registration.getStudent().getId() + " - "
                        + registration.getStudent().getName() + " | " + registration.getStatus());
            }
        }
        System.out.println("Registered participants: " + total);
        System.out.println("Available places: " + (activity.getCapacity() - total));
        System.out.println("Present: " + present);
        System.out.println("Absent: " + absent);
        System.out.println("Attendance not recorded: " + (total - present - absent));
        if (total > 0) {
            System.out.printf("Present / registered: %.1f%%%n", 100.0 * present / total);
        } else {
            System.out.println("Present / registered: N/A (no registrations)");
        }
    }

    // Lists registrations for an authorized student identity.
    public void displayStudentActivities(Scanner input) {
        if (access == null || !access.require(dataLoaded && access.getCurrentUser() != null)) { return; }
        String id = access.hasRole("MEMBER") ? access.getCurrentUser().getPersonId()
                : readField(input, "Enter student ID: ");
        if (id == null) { return; }
        Student student = studentManager.searchStudent(id);
        if (student == null) { System.out.println("Student not found."); return; }
        if (!access.require(access.isAdmin() || access.isOwnStudent(id))) { return; }
        student.displayInfo();
        int count = 0;
        for (int i = 0; i < registrationCount; i++) {
            if (registrations[i].getStudent().getId().equalsIgnoreCase(id)) {
                registrations[i].getActivity().displayInfo();
                System.out.println("Status: " + registrations[i].getStatus());
                count++;
            }
        }
        System.out.println("Total registered activities: " + count);
    }

    // Removes an unrecorded registration after confirmation and saves the array.
    public void cancelRegistration(Scanner input) {
        if (access == null || !access.require(!access.hasRole("MENTOR"))) { return; }
        if (access == null || !access.require(dataLoaded && access.getCurrentUser() != null)) { return; }
        String studentId = access.hasRole("MEMBER") ? access.getCurrentUser().getPersonId()
                : readField(input, "Enter student ID: ");
        if (studentId == null) { return; }
        String activityId = readField(input, "Enter activity ID: ");
        if (activityId == null) { return; }
        int index = findRegistration(studentId, activityId);
        if (index < 0) { System.out.println("Registration not found."); return; }
        if (!access.require(access.canManageClub(registrations[index].getActivity().getClub().getId())
                || access.isOwnStudent(studentId))) { return; }
        if (!registrations[index].getStatus().equals("REGISTERED")) {
            System.out.println("Attendance is recorded. Clear it first if it was entered by mistake.");
            return;
        }
        String confirmation = readField(input, "Cancel this registration? Enter YES: ");
        if (confirmation == null || !confirmation.equals("YES")) {
            System.out.println("Cancellation stopped.");
            return;
        }
        ActivityRegistration removed = registrations[index];
        // Shift remaining objects left to keep occupied positions together.
        for (int i = index; i < registrationCount - 1; i++) {
            registrations[i] = registrations[i + 1];
        }
        registrationCount--;
        registrations[registrationCount] = null;
        if (registrationFile.saveRegistrations(registrations, registrationCount)) {
            System.out.println("Registration cancelled and saved.");
        } else {
            // Restore the original position if saving failed.
            for (int i = registrationCount; i > index; i--) {
                registrations[i] = registrations[i - 1];
            }
            registrations[index] = removed;
            registrationCount++;
            System.out.println("The registration was not cancelled.");
        }
    }
}

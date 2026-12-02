// Project authors: Ange Maxime and Mbemba
import java.util.Scanner;

// Manages club membership lists and saves additions or removals.
public class MembershipManagement {
    private AccessControl access;

    // Shares the permission checks used by the main application.
    public void setAccessControl(AccessControl access) { this.access = access; }

    // Fixed-size storage; the count tracks used entries, not total capacity.
    private Membership[] memberships = new Membership[1000];
    private int membershipCount = 0;
    private MembershipFile membershipFile = new MembershipFile();
    private StudentManagement studentManager;
    private ClubManagement clubManager;
    private boolean dataLoaded;

    // Loads stored records after the required related data is available.
    public MembershipManagement(StudentManagement studentManager, ClubManagement clubManager) {
        // Share the managers used by the other menus.
        this.studentManager = studentManager;
        this.clubManager = clubManager;
        if (!studentManager.isDataLoaded() || !clubManager.isDataLoaded()) {
            System.out.println("Memberships require valid student and club data.");
            return;
        }
        int loadedCount = membershipFile.loadMemberships(memberships, studentManager, clubManager);
        dataLoaded = loadedCount >= 0;
        if (dataLoaded) {
            membershipCount = loadedCount;
        }
    }

    // Reports whether startup loading completed successfully.
    public boolean isDataLoaded() { return dataLoaded; }

    // Repeats this menu and calls the method selected by the user.
    public void runMenu(Scanner input) {
        if (access == null || !access.require(access.isAdmin() || access.hasRole("OFFICER"))) { return; }
        if (!dataLoaded) {
            System.out.println("Correct the data files and restart before managing memberships.");
            return;
        }
        boolean running = true;
        while (running) {
            System.out.println("\n=== Memberships ===");
            System.out.println("1. Register a student in a club");
            System.out.println("2. Display members of a club");
            System.out.println("3. Display clubs of a student");
            System.out.println("4. Remove a member from a club");
            System.out.println("0. Back to main menu");
            System.out.print("Enter your choice: ");
            if (!input.hasNextLine()) {
                break;
            }
            String choice = input.nextLine().trim();
            switch (choice) {
                case "1":
                    addMembership(input);
                    break;
                case "2":
                    displayClubMembers(input);
                    break;
                case "3":
                    displayStudentClubs(input);
                    break;
                case "4":
                    removeMembership(input);
                    break;
                case "0":
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Enter a number from 0 to 4.");
            }
        }
    }

    // Searches the used array entries; returns null if no match exists.
    public Membership searchMembership(String studentId, String clubId) {
        for (int i = 0; i < membershipCount; i++) {
            if (memberships[i].getStudent().getId().equalsIgnoreCase(studentId)
                    && memberships[i].getClub().getId().equalsIgnoreCase(clubId)) {
                return memberships[i];
            }
        }
        return null;
    }

    // Checks the student, club, and duplicate membership before saving.
    public void addMembership(Scanner input) {
        if (access == null || !access.require(dataLoaded && (access.isAdmin() || access.hasRole("OFFICER")))) { return; }
        if (membershipCount == memberships.length) {
            System.out.println("The membership array is full.");
            return;
        }
        System.out.print("Enter student ID: ");
        if (!input.hasNextLine()) {
            return;
        }
        Student student = studentManager.searchStudent(input.nextLine().trim());
        if (student == null) {
            System.out.println("Student not found. Add the student first.");
            return;
        }
        System.out.print("Enter club ID: ");
        if (!input.hasNextLine()) {
            return;
        }
        Club club = clubManager.searchClub(input.nextLine().trim());
        if (club == null) {
            System.out.println("Club not found. Add the club first.");
            return;
        }
        if (!access.require(access.canManageClub(club.getId()))) { return; }
        if (searchMembership(student.getId(), club.getId()) != null) {
            System.out.println("This student is already registered in this club.");
            return;
        }

        memberships[membershipCount] = new Membership(student, club);
        membershipCount++;
        if (membershipFile.saveMemberships(memberships, membershipCount)) {
            System.out.println("Membership added and saved.");
        } else {
            membershipCount--;
            memberships[membershipCount] = null;
            System.out.println("The membership was not added.");
        }
    }

    // Lists the students belonging to the selected authorized club.
    public void displayClubMembers(Scanner input) {
        if (access == null || !access.require(dataLoaded && (access.isAdmin() || access.hasRole("OFFICER")))) { return; }
        System.out.print("Enter club ID: ");
        if (!input.hasNextLine()) {
            return;
        }
        Club club = clubManager.searchClub(input.nextLine().trim());
        if (club == null) {
            System.out.println("Club not found.");
            return;
        }
        if (!access.require(access.canManageClub(club.getId()))) { return; }
        System.out.println("Members of " + club.getName() + ":");
        int count = 0;
        for (int i = 0; i < membershipCount; i++) {
            if (memberships[i].getClub().getId().equalsIgnoreCase(club.getId())) {
                memberships[i].getStudent().displayInfo();
                count++;
            }
        }
        System.out.println("Total members: " + count);
    }

    // Lists the student memberships visible to the current user.
    public void displayStudentClubs(Scanner input) {
        if (access == null || !access.require(dataLoaded && (access.isAdmin() || access.hasRole("OFFICER")))) { return; }
        System.out.print("Enter student ID: ");
        if (!input.hasNextLine()) {
            return;
        }
        Student student = studentManager.searchStudent(input.nextLine().trim());
        if (student == null) {
            System.out.println("Student not found.");
            return;
        }
        System.out.println("Clubs of " + student.getName() + ":");
        int count = 0;
        for (int i = 0; i < membershipCount; i++) {
            if (memberships[i].getStudent().getId().equalsIgnoreCase(student.getId())
                    && access.canManageClub(memberships[i].getClub().getId())) {
                memberships[i].getClub().displayInfo();
                count++;
            }
        }
        System.out.println("Total clubs: " + count);
    }
    // Removes a membership and closes the array gap; restores it if saving fails.
    public void removeMembership(Scanner input) {
        if (access == null || !access.require(dataLoaded && (access.isAdmin() || access.hasRole("OFFICER")))) { return; }
        System.out.print("Enter student ID: ");
        if (!input.hasNextLine()) { return; }
        String studentId = input.nextLine().trim();
        System.out.print("Enter club ID: ");
        if (!input.hasNextLine()) { return; }
        String clubId = input.nextLine().trim();
        if (!access.require(access.canManageClub(clubId))) { return; }
        if (access.isAssignedOfficer(studentId, clubId)) {
            System.out.println("Remove the officer assignment before removing this membership.");
            return;
        }
        int index = -1;
        for (int i = 0; i < membershipCount; i++) {
            if (memberships[i].getStudent().getId().equalsIgnoreCase(studentId)
                    && memberships[i].getClub().getId().equalsIgnoreCase(clubId)) {
                index = i;
                break;
            }
        }
        if (index < 0) { System.out.println("Membership not found."); return; }
        System.out.print("Remove this membership? Enter YES: ");
        if (!input.hasNextLine() || !input.nextLine().trim().equals("YES")) {
            System.out.println("Removal cancelled.");
            return;
        }
        Membership removed = memberships[index];
        // Keep occupied array positions together after removal.
        for (int i = index; i < membershipCount - 1; i++) {
            memberships[i] = memberships[i + 1];
        }
        memberships[--membershipCount] = null;
        if (membershipFile.saveMemberships(memberships, membershipCount)) {
            System.out.println("Membership removed and saved.");
        } else {
            // Restore the original object and order when writing fails.
            for (int i = membershipCount; i > index; i--) {
                memberships[i] = memberships[i - 1];
            }
            memberships[index] = removed;
            membershipCount++;
            System.out.println("The membership was not removed.");
        }
    }
}

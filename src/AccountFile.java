// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Scanner;

// Loads and saves user accounts and club assignments in TXT files.
public class AccountFile {
    // Reads and validates TXT records before storing objects in the array.
    public int loadUsers(User[] users, StudentManagement students, FacultyManagement faculty) {
        int count = 0;
        boolean hasAdmin = false;
        try (Scanner reader = new Scanner(new File("users.txt"), "UTF-8")) {
            while (reader.hasNextLine()) {
                String[] fields = reader.nextLine().split("\\|", -1);
                if (fields.length != 4 || count == users.length) {
                    throw new IOException("Invalid user record or full array.");
                }
                for (int i = 0; i < fields.length; i++) {
                    if (fields[i].isEmpty() || !fields[i].equals(fields[i].trim())) {
                        throw new IOException("Empty field or surrounding spaces in users.txt.");
                    }
                }
                String role = fields[2];
                if (fields[0].equals("0") || !User.isValidRole(role)
                        || (role.equals("ADMIN") && !fields[3].equals("-"))
                        || (role.equals("MENTOR") && faculty.searchFaculty(fields[3]) == null)
                        || ((role.equals("MEMBER") || role.equals("OFFICER"))
                        && students.searchStudent(fields[3]) == null)) {
                    throw new IOException("Invalid role or person ID.");
                }
                for (int i = 0; i < count; i++) {
                    if (users[i].getUsername().equalsIgnoreCase(fields[0])
                            || (samePersonType(users[i].getRole(), role)
                            && users[i].getPersonId().equalsIgnoreCase(fields[3]))) {
                        throw new IOException("Duplicate username or person account.");
                    }
                }
                users[count++] = new User(fields[0], fields[1], role, fields[3]);
                if (role.equals("ADMIN")) { hasAdmin = true; }
            }
            if (reader.ioException() != null) { throw reader.ioException(); }
            if (!hasAdmin) { throw new IOException("An administrator account is required."); }
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load users.txt: " + exception.getMessage());
            return -1;
        }
    }

    // A student cannot obtain two accounts to bypass identity-based restrictions.
    public static boolean samePersonType(String first, String second) {
        return (first.equals("MENTOR") && second.equals("MENTOR"))
                || ((first.equals("MEMBER") || first.equals("OFFICER"))
                && (second.equals("MEMBER") || second.equals("OFFICER")));
    }

    // Writes used array entries to a temporary file before replacing the saved file.
    public boolean saveUsers(User[] users, int count) {
        File temporary = new File("users.txt.tmp");
        try {
            try (PrintWriter writer = new PrintWriter(temporary, "UTF-8")) {
                for (int i = 0; i < count; i++) {
                    User user = users[i];
                    writer.println(user.getUsername() + "|" + user.getPassword() + "|"
                            + user.getRole() + "|" + user.getPersonId());
                }
                if (writer.checkError()) { throw new IOException("Writing accounts failed."); }
            }
            Files.move(temporary.toPath(), new File("users.txt").toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save accounts: " + exception.getMessage());
            return false;
        }
    }

    // Reads and validates TXT records before storing objects in the array.
    public int loadAssignments(ClubAssignment[] assignments, User[] users, int userCount,
                               ClubManagement clubs, MembershipManagement memberships) {
        int count = 0;
        try (Scanner reader = new Scanner(new File("club_assignments.txt"), "UTF-8")) {
            while (reader.hasNextLine()) {
                String[] fields = reader.nextLine().split("\\|", -1);
                if (fields.length != 2 || count == assignments.length) {
                    throw new IOException("Invalid assignment record or full array.");
                }
                User user = null;
                for (int i = 0; i < userCount; i++) {
                    if (users[i].getUsername().equalsIgnoreCase(fields[0].trim())) { user = users[i]; break; }
                }
                Club club = clubs.searchClub(fields[1].trim());
                if (user == null || club == null || (!user.hasRole("OFFICER") && !user.hasRole("MENTOR"))
                        || (user.hasRole("OFFICER")
                        && memberships.searchMembership(user.getPersonId(), club.getId()) == null)) {
                    throw new IOException("Invalid officer, mentor or club assignment.");
                }
                for (int i = 0; i < count; i++) {
                    if (assignments[i].getUser() == user && assignments[i].getClub() == club) {
                        throw new IOException("Duplicate assignment.");
                    }
                }
                assignments[count++] = new ClubAssignment(user, club);
            }
            if (reader.ioException() != null) { throw reader.ioException(); }
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load club assignments: " + exception.getMessage());
            return -1;
        }
    }

    // Writes used array entries to a temporary file before replacing the saved file.
    public boolean saveAssignments(ClubAssignment[] assignments, int count) {
        File temporary = new File("club_assignments.txt.tmp");
        try {
            try (PrintWriter writer = new PrintWriter(temporary, "UTF-8")) {
                for (int i = 0; i < count; i++) {
                    writer.println(assignments[i].getUser().getUsername() + "|"
                            + assignments[i].getClub().getId());
                }
                if (writer.checkError()) { throw new IOException("Writing assignments failed."); }
            }
            Files.move(temporary.toPath(), new File("club_assignments.txt").toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save assignments: " + exception.getMessage());
            return false;
        }
    }
}

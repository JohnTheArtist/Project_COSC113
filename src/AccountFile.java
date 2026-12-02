// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.BufferedWriter;
import java.io.FileWriter;

// Loads and saves user accounts and club assignments in TXT files.
public class AccountFile {
    // Reads and validates TXT records before storing objects in the array.
    public int loadUsers(User[] users, StudentManagement students, FacultyManagement faculty) {
        int count = 0;
        boolean hasAdmin = false;
        try (BufferedReader reader = new BufferedReader(new FileReader(new File("users.txt")))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\\|", -1);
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

    // Rewrites the TXT file with the used array entries, using the class File I/O pattern.
    public boolean saveUsers(User[] users, int count) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("users.txt"))) {
            for (int i = 0; i < count; i++) {
                User user = users[i];
                writer.write(user.getUsername() + "|" + user.getPassword() + "|"
                        + user.getRole() + "|" + user.getPersonId());
                writer.newLine();
            }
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
        try (BufferedReader reader = new BufferedReader(new FileReader(new File("club_assignments.txt")))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\\|", -1);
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
            return count;
        } catch (IOException exception) {
            System.out.println("Could not load club assignments: " + exception.getMessage());
            return -1;
        }
    }

    // Rewrites the TXT file with the used array entries, using the class File I/O pattern.
    public boolean saveAssignments(ClubAssignment[] assignments, int count) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("club_assignments.txt"))) {
            for (int i = 0; i < count; i++) {
                writer.write(assignments[i].getUser().getUsername() + "|"
                        + assignments[i].getClub().getId());
                writer.newLine();
            }
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save assignments: " + exception.getMessage());
            return false;
        }
    }
}

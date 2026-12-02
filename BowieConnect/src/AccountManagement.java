// Project authors: Ange Maxime and Mbemba
import java.util.Scanner;

// Manages login accounts, roles, and officer or mentor club assignments.
public class AccountManagement {
    // Fixed-size storage; the count tracks used entries, not total capacity.
    private User[] users = new User[200];
    private int userCount;
    private ClubAssignment[] assignments = new ClubAssignment[1000];
    private int assignmentCount;
    private AccountFile file = new AccountFile();
    private StudentManagement students;
    private FacultyManagement faculty;
    private ClubManagement clubs;
    private MembershipManagement memberships;
    private boolean dataLoaded;

    // Loads stored records after the required related data is available.
    public AccountManagement(StudentManagement students, FacultyManagement faculty,
                             ClubManagement clubs, MembershipManagement memberships) {
        this.students = students;
        this.faculty = faculty;
        this.clubs = clubs;
        this.memberships = memberships;
        if (!students.isDataLoaded() || !faculty.isDataLoaded()
                || !clubs.isDataLoaded() || !memberships.isDataLoaded()) { return; }
        int loaded = file.loadUsers(users, students, faculty);
        if (loaded < 0) { return; }
        userCount = loaded;
        loaded = file.loadAssignments(assignments, users, userCount, clubs, memberships);
        if (loaded < 0) { return; }
        assignmentCount = loaded;
        dataLoaded = true;
    }

    // Reports whether startup loading completed successfully.
    public boolean isDataLoaded() { return dataLoaded; }

    // Searches the used array entries; returns null if no match exists.
    public User searchUser(String username) {
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUsername().equalsIgnoreCase(username)) { return users[i]; }
        }
        return null;
    }

    // Finds the account and compares the password exactly.
    public User authenticate(String username, String password) {
        if (!dataLoaded) { return null; }
        User user = searchUser(username);
        if (user != null && user.getPassword().equals(password)) { return user; }
        return null;
    }

    // Checks whether an account has an assignment to this club.
    public boolean isAssigned(String username, String clubId) {
        for (int i = 0; i < assignmentCount; i++) {
            if (assignments[i].getUser().getUsername().equalsIgnoreCase(username)
                    && assignments[i].getClub().getId().equalsIgnoreCase(clubId)) { return true; }
        }
        return false;
    }

    // Finds an officer account linked to this student and club.
    public boolean isAssignedOfficer(String studentId, String clubId) {
        for (int i = 0; i < assignmentCount; i++) {
            User user = assignments[i].getUser();
            if (user.hasRole("OFFICER") && user.getPersonId().equalsIgnoreCase(studentId)
                    && assignments[i].getClub().getId().equalsIgnoreCase(clubId)) { return true; }
        }
        return false;
    }

    // Reads one input line; returns null when console input ends.
    private String read(Scanner input, String prompt) {
        System.out.print(prompt);
        return input.hasNextLine() ? input.nextLine().trim() : null;
    }

    // Rejects missing text and the separator used in TXT records.
    private boolean valid(String value) {
        return value != null && !value.isEmpty() && !value.contains("|");
    }

    // Lists the club assignments this user is allowed to see.
    public void displayAssignments(AccessControl access) {
        if (access.getCurrentUser() == null) { return; }
        int count = 0;
        for (int i = 0; i < assignmentCount; i++) {
            ClubAssignment assignment = assignments[i];
            if (access.isAdmin() || assignment.getUser() == access.getCurrentUser()) {
                System.out.print(assignment.getUser().getUsername() + " | "
                        + assignment.getUser().getRole() + " | ");
                assignment.getClub().displayInfo();
                count++;
            }
        }
        System.out.println("Assignments: " + count);
    }

    // Repeats this menu and calls the method selected by the user.
    public void runMenu(Scanner input, AccessControl access) {
        if (!access.require(dataLoaded && access.isAdmin())) { return; }
        while (true) {
            System.out.println("\n=== Accounts and club assignments ===");
            System.out.println("1. Display accounts\n2. Add account\n3. Reset password");
            System.out.println("4. Assign officer or mentor\n5. Remove assignment\n6. Display assignments\n7. Change student account role\n0. Back");
            String choice = read(input, "Enter your choice: ");
            if (choice == null || choice.equals("0")) { return; }
            switch (choice) {
                case "1":
                    for (int i = 0; i < userCount; i++) { users[i].displayInfo(); }
                    break;
                case "2": addUser(input); break;
                case "3": resetPassword(input); break;
                case "4": changeAssignment(input, false); break;
                case "5": changeAssignment(input, true); break;
                case "6": displayAssignments(access); break;
                case "7": changeStudentRole(input); break;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    // Validates the person and role before saving a new account.
    private void addUser(Scanner input) {
        if (userCount == users.length) { System.out.println("The user array is full."); return; }
        String username = read(input, "Enter username: ");
        if (!valid(username) || username.equals("0") || searchUser(username) != null) {
            System.out.println("Invalid or duplicate username."); return;
        }
        String password = read(input, "Enter demonstration password: ");
        if (!valid(password)) { System.out.println("Invalid password."); return; }
        String role = read(input, "Enter role (ADMIN, MENTOR, OFFICER, MEMBER): ");
        if (role == null) { return; }
        if (!User.isValidRole(role)) { System.out.println("Invalid role."); return; }
        String personId = "-";
        if (!role.equals("ADMIN")) {
            personId = read(input, role.equals("MENTOR") ? "Enter faculty ID: " : "Enter student ID: ");
            if (!valid(personId) || (role.equals("MENTOR") && faculty.searchFaculty(personId) == null)
                    || (!role.equals("MENTOR") && students.searchStudent(personId) == null)) {
                System.out.println("Person not found."); return;
            }
            for (int i = 0; i < userCount; i++) {
                if (AccountFile.samePersonType(users[i].getRole(), role)
                        && users[i].getPersonId().equalsIgnoreCase(personId)) {
                    System.out.println("This person already has an account."); return;
                }
            }
        }
        users[userCount++] = new User(username, password, role, personId);
        if (file.saveUsers(users, userCount)) { System.out.println("Account added and saved."); }
        else { users[--userCount] = null; System.out.println("Account was not added."); }
    }

    // Changes a password and restores it if saving fails.
    private void resetPassword(Scanner input) {
        String username = read(input, "Enter username: ");
        if (username == null) { return; }
        User user = searchUser(username);
        if (user == null) { System.out.println("Account not found."); return; }
        String password = read(input, "Enter new demonstration password: ");
        if (!valid(password)) { System.out.println("Invalid password."); return; }
        String oldPassword = user.getPassword();
        user.setPassword(password);
        if (file.saveUsers(users, userCount)) { System.out.println("Password updated and saved."); }
        else { user.setPassword(oldPassword); System.out.println("Password was not changed."); }
    }

    // Adds or removes a club assignment and saves the updated array.
    private void changeAssignment(Scanner input, boolean remove) {
        String username = read(input, "Enter officer or mentor username: ");
        if (username == null) { return; }
        User user = searchUser(username);
        if (user == null || (!user.hasRole("OFFICER") && !user.hasRole("MENTOR"))) {
            System.out.println("An officer or mentor account is required."); return;
        }
        String clubId = read(input, "Enter club ID: ");
        if (clubId == null) { return; }
        Club club = clubs.searchClub(clubId);
        if (club == null) { System.out.println("Club not found."); return; }
        int index = -1;
        for (int i = 0; i < assignmentCount; i++) {
            if (assignments[i].getUser() == user && assignments[i].getClub() == club) { index = i; break; }
        }
        if (remove) {
            if (index < 0) { System.out.println("Assignment not found."); return; }
            ClubAssignment removed = assignments[index];
            for (int i = index; i < assignmentCount - 1; i++) { assignments[i] = assignments[i + 1]; }
            assignments[--assignmentCount] = null;
            if (file.saveAssignments(assignments, assignmentCount)) { System.out.println("Assignment removed and saved."); }
            else {
                for (int i = assignmentCount; i > index; i--) { assignments[i] = assignments[i - 1]; }
                assignments[index] = removed;
                assignmentCount++;
                System.out.println("Assignment was not removed.");
            }
        } else {
            if (index >= 0) { System.out.println("Duplicate assignment."); return; }
            if (assignmentCount == assignments.length) { System.out.println("Assignment array is full."); return; }
            if (user.hasRole("OFFICER") && memberships.searchMembership(user.getPersonId(), clubId) == null) {
                System.out.println("Add the officer to this club's membership first."); return;
            }
            assignments[assignmentCount++] = new ClubAssignment(user, club);
            if (file.saveAssignments(assignments, assignmentCount)) { System.out.println("Assignment added and saved."); }
            else { assignments[--assignmentCount] = null; System.out.println("Assignment was not added."); }
        }
    }
    // Changes MEMBER/OFFICER roles without leaving invalid officer assignments.
    private void changeStudentRole(Scanner input) {
        String username = read(input, "Enter student username: ");
        if (username == null) { return; }
        User user = searchUser(username);
        if (user == null || (!user.hasRole("MEMBER") && !user.hasRole("OFFICER"))) {
            System.out.println("A student account is required."); return;
        }
        String role = read(input, "Enter new role (MEMBER or OFFICER): ");
        if (role == null) { return; }
        if (!role.equals("MEMBER") && !role.equals("OFFICER")) {
            System.out.println("Invalid student role."); return;
        }
        if (role.equals("MEMBER")) {
            for (int i = 0; i < assignmentCount; i++) {
                if (assignments[i].getUser() == user) {
                    System.out.println("Remove this officer's club assignments first."); return;
                }
            }
        }
        String oldRole = user.getRole();
        user.setRole(role);
        if (file.saveUsers(users, userCount)) { System.out.println("Role updated and saved."); }
        else { user.setRole(oldRole); System.out.println("Role was not changed."); }
    }
}

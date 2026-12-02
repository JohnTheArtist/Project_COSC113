// Project authors: Ange Maxime and Mbemba
import java.util.Scanner;

// Connects all modules and controls login and the main menu.
public class BowieConnect {
    // Load referenced objects before loading links between them.
    private ClubManagement clubManager = new ClubManagement();
    private StudentManagement studentManager = new StudentManagement();
    private FacultyManagement facultyManager = new FacultyManagement();
    private MembershipManagement membershipManager = new MembershipManagement(studentManager, clubManager);
    private CampusLocationManagement locationManager = new CampusLocationManagement();
    private ActivityManagement activityManager = new ActivityManagement(clubManager, locationManager);
    private ActivityRegistrationManagement registrationManager =
            new ActivityRegistrationManagement(studentManager, activityManager);
    private AccountManagement accounts =
            new AccountManagement(studentManager, facultyManager, clubManager, membershipManager);
    private AccessControl access = new AccessControl(accounts);

    private MeetingManagement meetingManager =
            new MeetingManagement(clubManager, locationManager, studentManager, membershipManager, access, activityManager);

    private MentorFeedbackManagement feedbackManager =
            new MentorFeedbackManagement(clubManager, facultyManager, access);

    private ElectionManagement electionManager =
            new ElectionManagement(clubManager, studentManager, membershipManager, access);

    // Shares access control and scheduling dependencies between the managers.
    public BowieConnect() {
        clubManager.setAccessControl(access);
        studentManager.setAccessControl(access);
        facultyManager.setAccessControl(access);
        membershipManager.setAccessControl(access);
        activityManager.setAccessControl(access);
        activityManager.connectScheduling(meetingManager, registrationManager);
        registrationManager.setAccessControl(access);
    }

    // Loads must succeed before login; logout returns to the login prompt.
    public void run() {
        if (!accounts.isDataLoaded() || !activityManager.isDataLoaded() || !registrationManager.isDataLoaded()
                || !meetingManager.isDataLoaded() || !feedbackManager.isDataLoaded() || !electionManager.isDataLoaded()) {
            System.out.println("Startup stopped. Correct or restore the data files, then restart.");
            return;
        }
        Scanner input = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.print("\nUsername (0 to exit): ");
            if (!input.hasNextLine()) { break; }
            String username = input.nextLine().trim();
            if (username.equals("0")) { break; }
            System.out.print("Password: ");
            if (!input.hasNextLine()) { break; }
            // Password comparison is case-sensitive, unlike username lookup.
            User user = accounts.authenticate(username, input.nextLine());
            if (user == null) { System.out.println("Invalid username or password."); continue; }
            access.setCurrentUser(user);
            System.out.println("Signed in: " + user.getUsername() + " | " + user.getRole());
            running = runSession(input);
            access.setCurrentUser(null);
        }
        System.out.println("Goodbye!");
        input.close();
    }

    // Routes menu choices and returns false when the user exits.
    private boolean runSession(Scanner input) {
        while (true) {
            System.out.println("\n=== BowieConnect ===");
            if (access.isAdmin()) {
                System.out.println("1. Manage clubs\n2. Manage students\n3. Manage memberships");
                System.out.println("4. Manage activities\n5. Registrations, attendance and reports");
                System.out.println("6. Manage faculty\n7. Accounts and club assignments");
            } else if (access.hasRole("OFFICER")) {
                System.out.println("3. Manage memberships in assigned clubs\n4. Manage assigned club activities");
                System.out.println("5. Registrations, attendance and reports\n8. My club assignments");
            } else if (access.hasRole("MENTOR")) {
                System.out.println("4. Review assigned club activities\n5. Review activity reports\n8. My club assignments");
            } else {
                System.out.println("5. My activity registrations");
            }
            System.out.println("9. Upcoming activities");
            if (access.isAdmin()) { System.out.println("10. Manage campus locations"); }
            if (!access.hasRole("MEMBER")) { System.out.println("11. Club meetings and reports"); }
            if (!access.hasRole("MEMBER")) { System.out.println("12. Mentor feedback and recommendations"); }
            System.out.println("13. Club elections and voting");
            System.out.println("L. Log out\n0. Exit");
            System.out.print("Enter your choice: ");
            if (!input.hasNextLine()) { return false; }
            String choice = input.nextLine().trim();
            switch (choice) {
                case "1":
                    if (access.require(access.isAdmin())) { clubManager.runMenu(input); }
                    break;
                case "2":
                    if (access.require(access.isAdmin())) { studentManager.runMenu(input); }
                    break;
                case "3":
                    if (access.require(access.isAdmin() || access.hasRole("OFFICER"))) { membershipManager.runMenu(input); }
                    break;
                case "4":
                    if (access.require(!access.hasRole("MEMBER"))) { activityManager.runMenu(input); }
                    break;
                case "5": registrationManager.runMenu(input); break;
                case "6":
                    if (access.require(access.isAdmin())) { facultyManager.runMenu(input); }
                    break;
                case "7": accounts.runMenu(input, access); break;
                case "8": accounts.displayAssignments(access); break;
                case "9": activityManager.displayUpcomingActivities(); break;
                case "10": locationManager.runMenu(input, access, meetingManager, activityManager); break;
                case "11": meetingManager.runMenu(input); break;
                case "12": feedbackManager.runMenu(input); break;
                case "13": electionManager.runMenu(input); break;
                case "L": case "l": return true;
                case "0": return false;
                default: System.out.println("Invalid choice.");
            }
        }
    }
}

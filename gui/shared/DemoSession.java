// Shares the live demonstration workflow between the Swing and JavaFX windows.
final class DemoSession {
    private final ClubManagement clubs = new ClubManagement();
    private final StudentManagement students = new StudentManagement();
    private final FacultyManagement faculty = new FacultyManagement();
    private final MembershipManagement memberships = new MembershipManagement(students, clubs);
    private final AccountManagement accounts = new AccountManagement(students, faculty, clubs, memberships);
    private final AccessControl access = new AccessControl(accounts);
    private final StringBuilder transcript = new StringBuilder();

    private String pendingUser = "";
    private String pendingClub = "";
    private String prompt = "Username";
    private String status = "";
    private boolean error;
    private boolean listed;
    private DemoTrace trace = DemoTrace.LOGIN;

    DemoSession() {
        clubs.setAccessControl(access);
        if (!accounts.isDataLoaded()) {
            throw new IllegalStateException("The demo data could not be loaded. Check the TXT files in the working directory.");
        }
        log("BowieConnect is ready.\nUsername:");
    }

    // Authenticate through the same account manager as the console application.
    void signIn(String username, String password) {
        if (signedIn()) { return; }
        username = username.trim();
        trace = DemoTrace.LOGIN;
        log("Username: " + username + "\nPassword: ••••••••");
        User user = accounts.authenticate(username, password);
        access.setCurrentUser(user);
        pendingUser = "";
        if (user == null) {
            prompt = "Username";
            message("Invalid username or password.", true);
            return;
        }
        prompt = "Command";
        message("Signed in as " + user.getUsername() + " (" + user.getRole() + ").", false);
        log(canEdit() ? "1: List clubs   4: Rename club   0: Sign out" : "0: Sign out");
    }

    void signOut() {
        access.setCurrentUser(null);
        listed = false;
        pendingUser = "";
        pendingClub = "";
        prompt = "Username";
        trace = DemoTrace.SIGN_OUT;
        message("Signed out.", false);
    }

    // Fetch a snapshot of the occupied array entries under the console's admin rule.
    void listClubs() {
        if (!canEdit()) {
            denyClubAccess();
            return;
        }
        listed = true;
        prompt = "Command";
        trace = DemoTrace.CLUBS;
        Club[] entries = clubs.getAdminClubs();
        log("> 1");
        for (Club club : entries) {
            log(club.getId() + " - " + club.getName());
        }
        message(entries.length == 0 ? "No clubs available." : entries.length + " clubs loaded.", false);
    }

    // The management class validates the change and writes clubs.txt on disk.
    boolean rename(String id, String name) {
        trace = DemoTrace.RENAME;
        String result = clubs.renameClub(id.trim(), name);
        if (result.equals("Access denied.")) { trace = DemoTrace.ACCESS_DENIED; }
        boolean saved = result.equals("Club updated and saved.");
        log("> 4 · " + id.trim());
        message(result, !saved);
        if (saved) {
            listed = true;
            pendingClub = "";
            prompt = "Command";
        }
        return saved;
    }

    // The embedded terminal routes to the same methods as the graphical controls.
    void submit(String line) {
        switch (prompt) {
            case "Username":
                if (!line.isBlank()) {
                    pendingUser = line.trim();
                    trace = DemoTrace.LOGIN;
                    log("Username: " + pendingUser + "\nPassword:");
                    prompt = "Password";
                }
                break;
            case "Password":
                signIn(pendingUser, line);
                break;
            case "Club ID":
                if (line.equals("0")) {
                    prompt = "Command";
                    break;
                }
                Club found = clubs.searchClub(line.trim());
                if (found == null) { message("Club not found.", true); }
                else {
                    pendingClub = found.getId();
                    log("Club: " + pendingClub + "\nNew club name:");
                    prompt = "New club name";
                }
                break;
            case "New club name":
                rename(pendingClub, line);
                break;
            default:
                switch (line.trim()) {
                    case "0": signOut(); break;
                    case "1": listClubs(); break;
                    case "4":
                        if (!canEdit()) { denyClubAccess(); }
                        else { prompt = "Club ID"; log("Club ID (0 to cancel):"); }
                        break;
                    default: message("Enter 1 to list clubs, 4 to rename, or 0 to sign out.", true);
                }
        }
    }

    private void denyClubAccess() {
        trace = DemoTrace.ACCESS_DENIED;
        message("Access denied. Administrator required.", true);
    }

    private void message(String message, boolean failed) {
        status = message;
        error = failed;
        log(message);
    }

    private void log(String line) {
        transcript.append(line).append('\n');
        if (transcript.length() > 12000) { transcript.delete(0, transcript.length() - 9000); }
    }

    boolean signedIn() { return access.getCurrentUser() != null; }
    boolean canEdit() { return clubs.canEditClubs(); }
    boolean listed() { return listed; }
    boolean error() { return error; }
    String prompt() { return prompt; }
    String status() { return status; }
    String transcript() { return transcript.toString(); }
    String role() { return signedIn() ? access.getCurrentUser().getRole() : "Signed out"; }
    String pendingUser() { return pendingUser; }
    DemoTrace trace() { return trace; }
    Club[] entries() { return clubs.getAdminClubs(); }
}

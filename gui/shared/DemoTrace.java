import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// Pairs each file in an action with a reading guide and groups of actual source lines.
enum DemoTrace {
    LOGIN("Sign in",
        new Excerpt("AccountManagement.java", "public User searchUser(", 14,
            "AccountManagement checks credentials",
            "This class owns the array of accounts loaded at startup. It finds a User by username and checks whether the supplied password belongs to that account.",
            "Both graphical launchers send the credentials to DemoSession, which calls authenticate. The method returns the matching User on success or null on failure. DemoSession uses that result to open the club screen or show the login error.",
            "Lab 8, Main.java lines 72–75, creates a User and compares credentials through getters and String.equals. BowieConnect uses the same comparison idea with a separate method, a User array and case-insensitive username lookup. The password still uses exact comparison.",
            "The username comparison ignores letter case. The password comparison preserves it. null is the result representing an unsuccessful sign-in.",
            new Group("for (int i = 0; i < userCount; i++)", 4, "Object arrays and a for loop",
                "Visit the occupied positions of the User array. equalsIgnoreCase compares the supplied username to each User's stored username. The early return stops the search at a match. If the loop finishes, null tells the caller there was no matching account."),
            new Group("if (!dataLoaded)", 4, "Guards, null, String.equals and short-circuit &&",
                "The first guard stops authentication when startup data is unavailable. The next lines fetch the User and check it before calling getPassword. Java's && short-circuits, so an unknown username cannot cause a getter call on null.")),
        permissions("The login result is assigned to the current session. Later, the desktop uses this class to decide whether to show administrator actions and allow calls to the club manager."),
        new Excerpt("User.java", "public class User", 25,
            "User represents one account",
            "A User object groups private account fields: its username, password, role and linked person ID. The constructor initializes them when account data is loaded.",
            "AccountManagement asks the object for the stored username and password during authentication. Afterward, DemoSession gets the role for the screen and AccessControl asks whether the current User has the required role.",
            "Lab 8, User.java, has the same private username and password fields, a constructor, and getters. BowieConnect adds the role and person ID. The User class represents the data. The manager and access class decide what to do with it.",
            "A class is the definition. An object is one account created from that definition. A getter reads a field, while hasRole answers a yes-or-no question.",
            new Group("private String username", 4, "Encapsulation and String fields", "Each User has its own account information. private restricts direct field access to the class."),
            new Group("public User(", 6, "Constructor and this", "The constructor initializes the object. this identifies the fields of this particular User, which have the same names as the parameters."),
            new Group("public String getUsername()", 3, "Getters and return values", "These getters provide the values needed for lookup, password comparison, and the role badge."),
            new Group("public boolean hasRole(", 1, "Boolean method and String.equals", "The expression compares the account's role with the requested role and returns a boolean.")),
        new Excerpt("DemoSession.java", "void signIn(", 17,
            "DemoSession connects input to the screen",
            "DemoSession holds the state shared by the embedded terminal and the graphical controls. It tracks input prompts, messages, and which action is being explained.",
            "Pressing Enter on the terminal password prompt and clicking Sign in both reach this method. It sends the credentials to the account manager, registers the result with AccessControl, and changes the prompt and screen according to that result.",
            "Lab 8, Main.java lines 54–59 and 79–89, reads text after a button event and chooses between a welcome window and an error. This desktop version separates the event handler from the shared session logic. JavaFX event wiring is part of the optional desktop interface.",
            "Follow the order: input, authentication, session update, then feedback. The bullets in the terminal are a display choice. The real password is passed to the account manager.",
            new Group("username = username.trim()", 4, "String methods, method calls and return values", "Trim accidental spaces from the username, select the sign-in guide, print a fixed mask, then pass the actual credentials to authenticate."),
            new Group("access.setCurrentUser(user)", 7, "Object references, null and early return", "Store the authenticated object, or clear the session if the result is null. On failure, return early so the signed-in command menu is never opened."),
            new Group("prompt = \"Command\"", 3, "Assignment and conditional output", "Prepare the successful session and show the authenticated username and role. The terminal options depend on the permission check."))),
    CLUBS("List clubs",
        new Excerpt("ClubManagement.java", "public Club[] getAdminClubs()", 13,
            "ClubManagement provides the directory",
            "ClubManagement maintains a fixed-size Club array. clubCount is the number of records actually loaded. The directory reads a snapshot of those records under the administrator rule used by the console.",
            "Clicking List clubs or typing 1 asks the manager for the current records. It creates a new array with a new Club object per occupied position. The terminal and the graphical list read those copies, so the authoritative objects stay inside the manager.",
            "In FileIO_Exercise, Main.java lines 16–25, Student[] holds objects and a for loop creates and fills its entries. Here the loop also deals with an object array. The difference is that clubCount can be smaller than the storage capacity, so the loop stops at the occupied entries.",
            "An array's capacity and its number of populated records are different. The condition i < clubCount avoids unused slots. Copying the objects keeps a caller from editing the originals by changing the returned array.",
            new Group("if (!canEditClubs())", 1, "Boolean guard and early return", "Reject unauthorized reads at the manager level by returning an empty array. The session separately supplies an access-denied message."),
            new Group("Club[] snapshot", 4, "Object arrays, constructor and for loop", "Allocate space for exactly the records in use. For each element, call two getters and construct a copy with the same ID and name."),
            new Group("return snapshot", 1, "Return values", "Return the view data to the caller. This method reads the in-memory state and does not write the TXT file."),
            new Group("return dataLoaded && access", 1, "Boolean expression and short-circuit &&", "Require loaded data, an available permission service, and an administrator session. Short-circuit evaluation avoids using a missing service.")),
        club(false),
        new Excerpt("DemoSession.java", "void listClubs()", 15,
            "DemoSession shows the same result in two places",
            "The session connects a command or button click to the manager and stores the current message. The two desktop windows read the same kind of session state.",
            "Both inputs call listClubs. The session checks access, marks the directory as listed, and writes the same club IDs and names into the terminal. The graphical list reads the manager's snapshot when it redraws.",
            "FileIO_Exercise, Main.java lines 16–25, iterates through an object array using an index. This method uses an enhanced for loop to take each Club in order. Both loops visit array elements. The enhanced version fits this job because the index is unnecessary.",
            "One action produces an array of data that can be represented in two ways. A terminal line and a row on screen both read the object's properties.",
            new Group("if (!canEdit())", 4, "Conditional guard and early return", "Reject non-admin requests before fetching records or updating the visible list."),
            new Group("listed = true", 3, "Boolean, String and enum assignments", "For a permitted session, set the state for the list, command prompt and right-hand explanation."),
            new Group("Club[] entries", 5, "Enhanced for loop, getters and concatenation", "Read the snapshot, then build a terminal line for each record using the two getters and string concatenation."),
            new Group("message(entries.length", 1, "Array length and conditional expression", "Use the length of the copied array to report the count. The zero-record branch gives a clear message for an empty directory.")),
        permissions("The club manager calls isAdmin before returning a snapshot. The desktop only displays the listing controls for the administrator in this walkthrough.")),
    RENAME("Rename and save a club",
        new Excerpt("ClubManagement.java", "public String renameClub(", 15,
            "ClubManagement validates and coordinates the change",
            "This class owns the club objects. It decides whether a rename is allowed, selects the correct object, and coordinates the update with ClubFile.",
            "Both the Rename dialog and command 4 reach this method through DemoSession. The club ID tells the manager which object to change. The manager checks the session and input before modifying the name, then returns a result for the status shown in both views.",
            "Lab 9, StudentFile.java lines 33–46, finds the record with the right ID, changes that record and writes the results. BowieConnect follows the same find-update-save idea with a Club array. The use of oldName to undo a failed in-memory change is a design choice in this project.",
            "Keep these three jobs separate in your explanation: validation decides whether to proceed, setName changes memory, and saveClubs writes to disk. The rollback shown here restores the object. It cannot undo bytes already written to the TXT file.",
            new Group("if (!canEditClubs())", 3, "Boolean guard and early return", "Return early if the user lacks permission or the ID did not locate a club. The guards prevent an unauthorized change and avoid calling a setter on null."),
            new Group("name = name.trim()", 3, "String methods and input validation", "Remove surrounding spaces and reject invalid characters. A pipe separates fields and a line break ends a record, so neither belongs inside a club name."),
            new Group("String oldName = found.getName()", 2, "Local variable, getter and setter", "Keep a copy of the previous String before calling the setter. These lines change one object in memory, while its ID stays the same."),
            new Group("if (clubFile.saveClubs", 3, "Method call and boolean result", "Pass the existing array and occupied count to the writer. Return a success message only when the writer reports success."),
            new Group("found.setName(oldName)", 2, "Setter and rollback", "On failure, set the same object's name back to the value saved earlier. The interface can then keep showing the previous name.")),
        new Excerpt("ClubFile.java", "public boolean saveClubs(", 12,
            "ClubFile turns objects into TXT records",
            "ClubFile handles persistence. It reads records into Club objects at startup and writes the current array back to clubs.txt when the manager requests a save.",
            "ClubManagement has already changed the in-memory Club by the time it calls this method. The writer serializes each occupied array entry, including the renamed club. When you restart, the club loader reads the saved text again.",
            "Lab 6 File I/O, Main.java lines 11–32, uses try-with-resources and catches IOException when reading a text file. FileIO_Exercise, Main.java lines 7 and 28, names BufferedWriter as the intended write tool. Lab 9, StudentFile.java lines 33–46, demonstrates persisting an update with Files.write, a different API.",
            "The file contains text records, not Java objects in memory. The line uses ID, a pipe, then name. A successful return indicates the complete write. A failure during the direct rewrite can leave partial file contents.",
            new Group("try (BufferedWriter writer", 1, "FileWriter and try-with-resources", "Open clubs.txt for a full rewrite and wrap FileWriter in BufferedWriter. The try-with-resources block closes the writer when execution leaves the block."),
            new Group("for (int i = 0; i < count;", 4, "Object arrays, for loop and string formatting", "For each occupied position, build ID|name with getters and concatenation. newLine ends the current record so the next club gets its own line."),
            new Group("return true;", 5, "IOException and return values", "Report success if opening, writing and closing succeed. An IOException is caught, logged, and converted to false so the manager can report failure and restore its in-memory name.")),
        new Excerpt("clubs.txt", "", 100,
            "clubs.txt is the result on disk",
            "This tab displays the current text file. Each line stores one club, with its stable ID on the left and its name on the right of the pipe.",
            "A successful rename rewrites the file. Compare the selected club ID with its row in the middle panel. The ID stays the same and the name changes. Reopening the program reads the saved records.",
            "Lab 9, StudentFile.java lines 16–24 and 33–46, is the course comparison for reading lines, finding the matching ID, and writing the changed record. In BowieConnect, ClubFile.java contains those file operations.",
            "Use this tab as evidence during the presentation. Point at the exact record, then reopen the demo to show the stored value is loaded again."),
        club(true),
        new Excerpt("DemoSession.java", "boolean rename(", 14,
            "DemoSession reports the save result",
            "The session coordinates the terminal and graphical views. It converts the manager's result into a status message and chooses the right explanation to display.",
            "Whether the event was a dialog click or an entered terminal command, the session asks the same manager to rename the club. The graphical view refreshes from the manager so both entry paths show the same records after a successful save.",
            "Lab 8, Main.java lines 54–59 and 79–89, shows the input-event and result-message pattern. Here a method with String parameters delegates the work, and a boolean result tells the window when to refresh.",
            "The session displays the result. The manager owns the change and the file class owns the write. Following the calls explains the three panels.",
            new Group("trace = DemoTrace.RENAME", 6, "Enum, method call and String.equals", "Switch the right panel to the current action, pass the trimmed ID and supplied name to the manager, and display the returned result as success or error."),
                new Group("if (saved)", 6, "Boolean branch and return value", "On success, refresh the visible list and clear the pending club before returning to commands. A failed terminal rename can be retried with another name.")),
        permissions("Before changing the object's name or writing the file, the club manager asks whether the current user is an administrator. A denied attempt returns before the file writer is called.")),
    SIGN_OUT("Sign out",
        new Excerpt("DemoSession.java", "void signOut()", 9,
            "DemoSession resets the screen and terminal",
            "The session keeps the state used by the terminal, application and code panel.",
            "Clicking Sign out or entering 0 from the command prompt clears the active account, hides the club directory and returns to the username prompt.",
            "Lab 8, Main.java lines 79–89, changes what the user sees after a login result. This project adds a sign-out action. The Java concepts are a void method, assigning a null reference, resetting booleans and updating state.",
            "Sign-out clears the account and the in-progress commands. It does not delete the stored account or the club records.",
            new Group("access.setCurrentUser(null);", 4, "null reference and state reset", "Clear the current User, reset the list flag and discard the pending username and club ID."),
            new Group("prompt = \"Username\";", 3, "Assignment and method calls", "Return the terminal to the first prompt, select the sign-out explanation, and show the confirmation.")),
        permissions("On sign-out, DemoSession sets the current User to null. The short-circuit condition ensures future role checks return false until a new user signs in.")),
    ACCESS_DENIED("Club access denied",
        permissions("The requested club action is restricted to administrators in these desktop windows. When isAdmin returns false, the session stops that request before returning club records or attempting a write."),
        new Excerpt("ClubManagement.java", "public boolean canEditClubs()", 3,
            "ClubManagement guards the records",
            "The manager owns the array of clubs and checks access before permitting administrative operations.",
            "The session consults this check before listing or renaming clubs. In the denied case, the request ends with an access message. The user can still sign out from the terminal.",
            "Lab 8, Main.java lines 73–74, uses && to combine checks. Here the same operator combines three prerequisites. Each must be true before the next dependent check is evaluated.",
            "Hiding a button guides the user. Checking the role in the Java code protects the action even if someone enters the command directly.",
            new Group("return dataLoaded && access", 1, "Boolean expression and short-circuit &&", "Combine data readiness, an available permission service and an administrator role. The result is false as soon as one condition fails.")));

    final String title;
    final Excerpt[] excerpts;

    DemoTrace(String title, Excerpt... excerpts) {
        this.title = title;
        this.excerpts = excerpts;
    }

    private static Excerpt permissions(String reason) {
        return new Excerpt("AccessControl.java", "public void setCurrentUser(", 7,
                "AccessControl answers permission questions",
                "AccessControl holds the current User reference and centralizes role checks so that different parts of the application apply the same rules.",
                reason,
                "Lab 8, Main.java lines 73–74, combines two checks with &&. In this project the same operator guards a method call. The role policy and the separate AccessControl class are BowieConnect's organization of those concepts.",
                "Authentication finds out who signed in. Authorization determines what that authenticated user is allowed to do.",
                new Group("public void setCurrentUser(", 2, "Object reference and getter", "Store a User reference or null and expose the reference through the getter. This is session state that other classes can ask about."),
                new Group("public boolean isAdmin()", 1, "Boolean method and delegation", "A small boolean method gives the administrator test a meaningful name and delegates to the general role check."),
                new Group("return currentUser != null", 1, "Short-circuit && and null check", "The left operand checks that a session exists. Only then does Java call hasRole on the current User."));
    }

    private static Excerpt club(boolean editing) {
        return new Excerpt("Club.java", "public class Club", 24,
                "Club represents one record",
                "A Club object stores an ID and a name as private fields. The constructor sets up a club and the getters allow other classes to read its values.",
                editing
                        ? "ClubManagement saves the old name through getName and changes it through setName. ClubFile uses getId and getName to turn that same object into a record."
                        : "The club manager reads each existing ID and name and passes them to the constructor for a copy. The window and terminal use the getters to show or print the values.",
                "FileIO_Exercise, Student.java, uses private fields, a constructor and getters to represent one student. Club uses the same object structure. The setter adds a controlled way for the manager to update a field.",
                editing
                        ? "The setter affects only the object in memory. The ID stays unchanged, and the file-writing method is responsible for persistence."
                        : "The array contains Club objects. Each object supplies the two pieces of information for one display row.",
                new Group("private String id", 2, "Encapsulation and String fields", "These fields hold the information for one object. private restricts direct changes to fields from other classes."),
                new Group("public Club(String", 4, "Constructor and this", "The constructor receives the ID and name and assigns them to this object's fields."),
                new Group("public String getId()", 7, "Getters and return values", "These accessors return values for displaying, copying, or writing a club."),
                editing ? new Group("public void setName", 3, "Setter and void", "Assign the new name to this object's field. void means this setter returns no value.") : null);
    }

    record Group(String anchor, int count, String concept, String explanation) { }

    record Section(String heading, String body) { }

    record Reading(String code, List<Integer> highlights, List<Section> sections) { }

    // Matches groups inside the excerpt and uses the current file for line numbers.
    record Excerpt(String file, String anchor, int count, String title, String purpose,
                   String reason, String lesson, String takeaway, Group... groups) {
        private Path sourcePath() {
            if (file.endsWith(".txt")) { return Path.of(file); }
            if (file.equals("DemoSession.java")) {
                return DemoLook.asset(file).getParent().getParent().resolve("shared").resolve(file);
            }
            return Path.of(System.getProperty("bowie.source"), file);
        }

        String text() { return reading().code(); }

        Reading reading() {
            List<Section> sections = new ArrayList<>();
            List<Integer> highlights = new ArrayList<>();
            sections.add(new Section(file.endsWith(".txt") ? "What this file stores" : "What this class does", purpose));
            sections.add(new Section("Why it is involved in this action", reason));
            Path path = sourcePath();
            String code;
            try {
                List<String> lines = Files.readAllLines(path);
                int first = anchor.isEmpty() ? 0 : find(lines, anchor, 0, lines.size());
                if (first < 0) {
                    code = "No matching lines in " + file + ".";
                } else {
                    int end = Math.min(lines.size(), first + count);
                    StringBuilder source = new StringBuilder();
                    int indent = anchor.isEmpty() ? 0 : lines.get(first).indexOf(lines.get(first).stripLeading());
                    for (int i = first; i < end; i++) {
                        String line = lines.get(i);
                        if (!anchor.isEmpty()) {
                            source.append(String.format("%3d  ", i + 1));
                            line = line.substring(Math.min(indent, line.length()));
                        }
                        source.append(line).append('\n');
                    }
                    code = source.toString();
                    for (Group group : groups) {
                        if (group == null) { continue; }
                        int start = find(lines, group.anchor(), first, end);
                        if (start < 0) { continue; }
                        int last = Math.min(end, start + group.count());
                        String heading = start + 1 == last ? "Line " + last : "Lines " + (start + 1) + "–" + last;
                        sections.add(new Section(heading + " · " + group.concept(), group.explanation()));
                        for (int i = start; i < last; i++) { highlights.add(i - first); }
                    }
                }
            } catch (IOException exception) {
                code = "Cannot read " + path + ".";
            }
            sections.add(new Section("Java concepts and COSC 113", lesson));
            sections.add(new Section("What to remember", takeaway));
            return new Reading(code, highlights, sections);
        }

        private static int find(List<String> lines, String term, int from, int end) {
            for (int i = from; i < end; i++) {
                if (lines.get(i).contains(term)) { return i; }
            }
            return -1;
        }
    }
}

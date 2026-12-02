// Project authors: Ange Maxime and Mbemba
import java.time.LocalDate;
import java.util.Scanner;

// Lets assigned mentors write feedback and authorized users read it.
public class MentorFeedbackManagement {
    // Fixed-size storage; the count tracks used entries, not total capacity.
    private MentorFeedback[] feedback = new MentorFeedback[1000];
    private int count;
    private MentorFeedbackFile file = new MentorFeedbackFile();
    private ClubManagement clubs;
    private FacultyManagement faculty;
    private AccessControl access;
    private boolean dataLoaded;

    // Loads stored records after the required related data is available.
    public MentorFeedbackManagement(ClubManagement clubs, FacultyManagement faculty, AccessControl access) {
        this.clubs = clubs;
        this.faculty = faculty;
        this.access = access;
        if (!clubs.isDataLoaded() || !faculty.isDataLoaded()) { return; }
        int loaded = file.load(feedback, clubs, faculty);
        dataLoaded = loaded >= 0;
        if (dataLoaded) { count = loaded; }
    }

    // Reports whether startup loading completed successfully.
    public boolean isDataLoaded() { return dataLoaded; }

    // Searches the used array entries; returns null if no match exists.
    private MentorFeedback search(String id) {
        for (int i = 0; i < count; i++) {
            if (feedback[i].getId().equalsIgnoreCase(id)) { return feedback[i]; }
        }
        return null;
    }

    // Reads one input line; returns null when console input ends.
    private String read(Scanner input, String prompt) {
        System.out.print(prompt);
        return input.hasNextLine() ? input.nextLine().trim() : null;
    }

    // Rejects missing text and the separator used in TXT records.
    private boolean valid(String value) { return value != null && !value.isEmpty() && !value.contains("|"); }

    // Repeats this menu and calls the method selected by the user.
    public void runMenu(Scanner input) {
        if (!access.require(dataLoaded && (access.isAdmin() || access.hasRole("OFFICER") || access.hasRole("MENTOR")))) { return; }
        while (true) {
            System.out.println("\n=== Mentor feedback ===");
            System.out.println("1. Display authorized feedback\n2. Display feedback of a club\n3. Search feedback by ID");
            if (access.hasRole("MENTOR")) { System.out.println("4. Add recommendation\n5. Edit my recommendation"); }
            System.out.println("0. Back");
            String choice = read(input, "Enter your choice: ");
            if (choice == null || choice.equals("0")) { return; }
            switch (choice) {
                case "1": display(null); break;
                case "2":
                    String clubId = read(input, "Enter club ID: ");
                    if (clubId == null) { return; }
                    if (!access.require(access.canReviewClub(clubId))) { break; }
                    if (clubs.searchClub(clubId) == null) { System.out.println("Club not found."); break; }
                    display(clubId);
                    break;
                case "3":
                    String id = read(input, "Enter feedback ID: ");
                    if (id == null) { return; }
                    MentorFeedback found = search(id);
                    if (found == null) { System.out.println("Feedback not found."); }
                    else if (access.require(access.canReviewClub(found.getClub().getId()))) { found.displayInfo(); }
                    break;
                case "4": add(input); break;
                case "5": edit(input); break;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    // Lists feedback only for clubs the current user may review.
    private void display(String clubId) {
        int visible = 0;
        for (int i = 0; i < count; i++) {
            MentorFeedback item = feedback[i];
            if (access.canReviewClub(item.getClub().getId())
                    && (clubId == null || item.getClub().getId().equalsIgnoreCase(clubId))) {
                item.displayInfo();
                visible++;
            }
        }
        System.out.println("Feedback records: " + visible);
    }

    // Uses the logged-in mentor as author and saves a new recommendation.
    private void add(Scanner input) {
        if (!access.require(access.hasRole("MENTOR"))) { return; }
        if (count == feedback.length) { System.out.println("The feedback array is full."); return; }
        String id = read(input, "Enter new feedback ID: ");
        if (id == null) { return; }
        if (!valid(id) || search(id) != null) { System.out.println("Invalid or duplicate feedback ID."); return; }
        String clubId = read(input, "Enter club ID: ");
        if (clubId == null) { return; }
        if (!access.require(access.canReviewClub(clubId))) { return; }
        Club club = clubs.searchClub(clubId);
        if (club == null) { System.out.println("Club not found."); return; }
        String comment = read(input, "Enter recommendation (one line, no |): ");
        if (comment == null) { return; }
        if (!valid(comment)) { System.out.println("Recommendation cannot be empty or contain |."); return; }
        // The signed-in account determines the author; users cannot choose another author.
        Faculty author = faculty.searchFaculty(access.getCurrentUser().getPersonId());
        if (author == null) { System.out.println("Faculty author not found."); return; }
        feedback[count++] = new MentorFeedback(id, club, author, LocalDate.now().toString(), comment);
        if (file.save(feedback, count)) { System.out.println("Recommendation added and saved."); }
        else { feedback[--count] = null; System.out.println("Recommendation was not added."); }
    }

    // Allows an assigned mentor to edit only their own recommendation.
    private void edit(Scanner input) {
        if (!access.require(access.hasRole("MENTOR"))) { return; }
        String id = read(input, "Enter feedback ID: ");
        if (id == null) { return; }
        MentorFeedback item = search(id);
        if (item == null) { System.out.println("Feedback not found."); return; }
        if (!access.require(access.canReviewClub(item.getClub().getId())
                && item.getAuthor().getId().equalsIgnoreCase(access.getCurrentUser().getPersonId()))) { return; }
        String comment = read(input, "Enter new recommendation: ");
        if (comment == null) { return; }
        if (!valid(comment)) { System.out.println("Recommendation cannot be empty or contain |."); return; }
        String oldComment = item.getComment();
        item.setComment(comment);
        if (file.save(feedback, count)) { System.out.println("Recommendation updated and saved."); }
        else { item.setComment(oldComment); System.out.println("Recommendation was not changed."); }
    }
}

// Project authors: Ange Maxime and Mbemba
import java.util.Scanner;

// Manages election setup, eligible voting, and results after closing.
public class ElectionManagement {
    // Fixed-size storage; the count tracks used entries, not total capacity.
    private Election[] elections = new Election[100];
    private ElectionPosition[] positions = new ElectionPosition[300];
    private ElectionCandidate[] candidates = new ElectionCandidate[1000];
    private ElectionParticipation[] participation = new ElectionParticipation[1000];
    private int electionCount, positionCount, candidateCount, participationCount;
    private ElectionFile file = new ElectionFile();
    private ClubManagement clubs;
    private StudentManagement students;
    private MembershipManagement memberships;
    private AccessControl access;
    private boolean dataLoaded;

    // Loads stored records after the required related data is available.
    public ElectionManagement(ClubManagement clubs, StudentManagement students,
                              MembershipManagement memberships, AccessControl access) {
        this.clubs = clubs;
        this.students = students;
        this.memberships = memberships;
        this.access = access;
        if (!clubs.isDataLoaded() || !students.isDataLoaded() || !memberships.isDataLoaded()) { return; }
        int[] counts = file.load(elections, positions, candidates, participation, clubs, students);
        if (counts == null) { return; }
        electionCount = counts[0];
        positionCount = counts[1];
        candidateCount = counts[2];
        participationCount = counts[3];
        dataLoaded = true;
    }

    // Reports whether startup loading completed successfully.
    public boolean isDataLoaded() { return dataLoaded; }
    // Saves totals and participation markers together in one file.
    private boolean save() {
        return file.save(elections, electionCount, positions, positionCount,
                candidates, candidateCount, participation, participationCount);
    }
    // Reads one input line; returns null when console input ends.
    private String read(Scanner input, String prompt) {
        System.out.print(prompt);
        return input.hasNextLine() ? input.nextLine().trim() : null;
    }
    // Rejects missing text and the separator used in TXT records.
    private boolean valid(String text) { return text != null && !text.isEmpty() && !text.contains("|"); }
    // Finds an election by ID; returns null when it is not found.
    private Election election(String id) {
        for (int i = 0; i < electionCount; i++) { if (elections[i].getId().equalsIgnoreCase(id)) { return elections[i]; } }
        return null;
    }
    // Finds a position by ID; returns null when it is not found.
    private ElectionPosition position(String id) {
        for (int i = 0; i < positionCount; i++) { if (positions[i].getId().equalsIgnoreCase(id)) { return positions[i]; } }
        return null;
    }
    // Finds a candidate by ID; returns null when it is not found.
    private ElectionCandidate candidate(String id) {
        for (int i = 0; i < candidateCount; i++) { if (candidates[i].getId().equalsIgnoreCase(id)) { return candidates[i]; } }
        return null;
    }
    // Only MEMBER and OFFICER accounts represent potential student voters.
    private boolean studentRole() { return access.hasRole("MEMBER") || access.hasRole("OFFICER"); }
    // Checks current club membership using the logged-in student ID.
    private boolean isMember(Election e) {
        return studentRole() && memberships.searchMembership(access.getCurrentUser().getPersonId(), e.getClub().getId()) != null;
    }
    // Allows club reviewers, or members once the election is no longer a draft.
    private boolean canRead(Election e) {
        return access.canReviewClub(e.getClub().getId()) || (!e.getStatus().equals("DRAFT") && isMember(e));
    }
    // Limits election management to administrator or officer roles.
    private boolean managerRole() { return access.require(access.isAdmin() || access.hasRole("OFFICER")); }
    // Requires club management permission and a DRAFT election.
    private boolean draft(Election e) {
        if (!access.require(access.canManageClub(e.getClub().getId()))) { return false; }
        if (!e.getStatus().equals("DRAFT")) { System.out.println("The ballot can only be changed in DRAFT."); return false; }
        return true;
    }
    // Reads an election ID and looks up the corresponding object.
    private Election readElection(Scanner input) {
        String id = read(input, "Enter election ID: ");
        if (id == null) { return null; }
        Election e = election(id);
        if (e == null) { System.out.println("Election not found."); }
        return e;
    }

    // Repeats this menu and calls the method selected by the user.
    public void runMenu(Scanner input) {
        if (!access.require(dataLoaded && access.getCurrentUser() != null)) { return; }
        while (true) {
            System.out.println("\n=== Club elections ===\n1. Display authorized elections\n2. Display ballot");
            if (studentRole()) { System.out.println("3. Cast my vote"); }
            System.out.println("4. View closed-election results");
            if (access.isAdmin() || access.hasRole("OFFICER")) {
                System.out.println("5. Create draft election\n6. Edit draft title\n7. Add position\n8. Add candidate\n9. Open voting\n10. Close voting");
            }
            System.out.println("0. Back");
            String choice = read(input, "Enter your choice: ");
            if (choice == null || choice.equals("0")) { return; }
            switch (choice) {
                case "1":
                    int visible = 0;
                    for (int i = 0; i < electionCount; i++) {
                        if (canRead(elections[i])) { elections[i].displayInfo(); visible++; }
                    }
                    System.out.println("Visible elections: " + visible);
                    break;
                case "2": displayBallot(input); break;
                case "3": vote(input); break;
                case "4": results(input); break;
                case "5": create(input); break;
                case "6": updateTitle(input); break;
                case "7": addPosition(input); break;
                case "8": addCandidate(input); break;
                case "9": open(input); break;
                case "10": close(input); break;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    // Lists positions and candidates without revealing vote totals.
    private void displayBallot(Scanner input) {
        Election e = readElection(input);
        if (e == null || !access.require(canRead(e))) { return; }
        e.displayInfo();
        for (int i = 0; i < positionCount; i++) {
            if (positions[i].getElection() == e) {
                System.out.println(positions[i].getId() + " - " + positions[i].getName());
                for (int j = 0; j < candidateCount; j++) {
                    if (candidates[j].getPosition() == positions[i]) {
                        // Ballot display never includes tallies or voter participation.
                        System.out.println("  " + candidates[j].getId() + " - " + candidates[j].getStudent().getName());
                    }
                }
            }
        }
    }

    // Creates a draft election for a club the user may manage.
    private void create(Scanner input) {
        if (!managerRole()) { return; }
        if (electionCount == elections.length) { System.out.println("The election array is full."); return; }
        String id = read(input, "Enter new election ID: ");
        if (id == null) { return; }
        if (!valid(id) || election(id) != null) { System.out.println("Invalid or duplicate election ID."); return; }
        String clubId = read(input, "Enter club ID: ");
        if (clubId == null) { return; }
        if (!access.require(access.canManageClub(clubId))) { return; }
        Club club = clubs.searchClub(clubId);
        if (club == null) { System.out.println("Club not found."); return; }
        String title = read(input, "Enter election title: ");
        if (title == null) { return; }
        if (!valid(title)) { System.out.println("Invalid title."); return; }
        elections[electionCount++] = new Election(id, club, title, "DRAFT");
        if (save()) { System.out.println("Draft election saved."); }
        else { elections[--electionCount] = null; System.out.println("Election was not added."); }
    }

    // Changes the title only while the election is a draft.
    private void updateTitle(Scanner input) {
        if (!managerRole()) { return; }
        Election e = readElection(input);
        if (e == null || !draft(e)) { return; }
        String title = read(input, "Enter new title: ");
        if (title == null) { return; }
        if (!valid(title)) { System.out.println("Invalid title."); return; }
        String oldTitle = e.getTitle();
        e.setTitle(title);
        if (save()) { System.out.println("Election title saved."); }
        else { e.setTitle(oldTitle); System.out.println("Election title was not changed."); }
    }

    // Adds a uniquely named position to a draft election.
    private void addPosition(Scanner input) {
        if (!managerRole()) { return; }
        Election e = readElection(input);
        if (e == null || !draft(e)) { return; }
        if (positionCount == positions.length) { System.out.println("The position array is full."); return; }
        String id = read(input, "Enter new position ID: ");
        if (id == null) { return; }
        if (!valid(id) || position(id) != null) { System.out.println("Invalid or duplicate position ID."); return; }
        String name = read(input, "Enter position name: ");
        if (name == null) { return; }
        if (!valid(name)) { System.out.println("Invalid position name."); return; }
        for (int i = 0; i < positionCount; i++) {
            if (positions[i].getElection() == e && positions[i].getName().equalsIgnoreCase(name)) {
                System.out.println("That position name already exists in this election."); return;
            }
        }
        positions[positionCount++] = new ElectionPosition(id, e, name);
        if (save()) { System.out.println("Position added and saved."); }
        else { positions[--positionCount] = null; System.out.println("Position was not added."); }
    }

    // Adds an eligible club member as a candidate for a draft position.
    private void addCandidate(Scanner input) {
        if (!managerRole()) { return; }
        String positionId = read(input, "Enter position ID: ");
        if (positionId == null) { return; }
        ElectionPosition p = position(positionId);
        if (p == null) { System.out.println("Position not found."); return; }
        if (!draft(p.getElection())) { return; }
        if (candidateCount == candidates.length) { System.out.println("The candidate array is full."); return; }
        String id = read(input, "Enter new candidate ID: ");
        if (id == null) { return; }
        if (!valid(id) || candidate(id) != null) { System.out.println("Invalid or duplicate candidate ID."); return; }
        String studentId = read(input, "Enter candidate student ID: ");
        if (studentId == null) { return; }
        Student student = students.searchStudent(studentId);
        if (student == null || memberships.searchMembership(studentId, p.getElection().getClub().getId()) == null) {
            System.out.println("The candidate must be a current member of this club."); return;
        }
        for (int i = 0; i < candidateCount; i++) {
            if (candidates[i].getPosition() == p && candidates[i].getStudent() == student) {
                System.out.println("This student is already a candidate for this position."); return;
            }
        }
        candidates[candidateCount++] = new ElectionCandidate(id, p, student, 0);
        if (save()) { System.out.println("Candidate added and saved."); }
        else { candidates[--candidateCount] = null; System.out.println("Candidate was not added."); }
    }

    // Requires positions with eligible candidates before opening voting.
    private void open(Scanner input) {
        if (!managerRole()) { return; }
        Election e = readElection(input);
        if (e == null || !draft(e)) { return; }
        int totalPositions = 0;
        for (int i = 0; i < positionCount; i++) {
            if (positions[i].getElection() == e) {
                totalPositions++;
                int nominations = 0;
                for (int j = 0; j < candidateCount; j++) {
                    if (candidates[j].getPosition() == positions[i]) {
                        nominations++;
                        if (memberships.searchMembership(candidates[j].getStudent().getId(), e.getClub().getId()) == null) {
                            System.out.println("All candidates must still be club members before opening."); return;
                        }
                    }
                }
                if (nominations == 0) { System.out.println("Each position needs at least one candidate."); return; }
            }
        }
        if (totalPositions == 0) { System.out.println("Add at least one position before opening."); return; }
        e.setStatus("OPEN");
        if (save()) { System.out.println("Voting opened. Positions and candidates are now fixed."); }
        else { e.setStatus("DRAFT"); System.out.println("Voting was not opened."); }
    }

    // Checks eligibility and prior participation before recording one vote.
    private void vote(Scanner input) {
        if (!access.require(studentRole())) { return; }
        Election e = readElection(input);
        if (e == null) { return; }
        if (!access.require(isMember(e))) { return; }
        if (!e.getStatus().equals("OPEN")) { System.out.println("Voting is not open."); return; }
        String positionId = read(input, "Enter position ID: ");
        if (positionId == null) { return; }
        ElectionPosition p = position(positionId);
        if (p == null || p.getElection() != e) { System.out.println("Position does not belong to this election."); return; }
        // Use the logged-in identity so a user cannot vote as another student.
        Student voter = students.searchStudent(access.getCurrentUser().getPersonId());
        if (voter == null) { System.out.println("Student account not found."); return; }
        // The same student and position pair means this vote has already been used.
        // These references point to the shared objects loaded by the managers.
        for (int i = 0; i < participationCount; i++) {
            if (participation[i].getPosition() == p && participation[i].getStudent() == voter) {
                System.out.println("You have already voted for this position."); return;
            }
        }
        if (participationCount == participation.length) { System.out.println("The participation array is full."); return; }
        String candidateId = read(input, "Enter candidate ID: ");
        if (candidateId == null) { return; }
        ElectionCandidate c = candidate(candidateId);
        if (c == null || c.getPosition() != p) { System.out.println("Candidate does not belong to this position."); return; }
        String confirmation = read(input, "Submit this vote? Enter YES: ");
        if (confirmation == null || !confirmation.equals("YES")) { System.out.println("Vote cancelled."); return; }
        c.setVotes(c.getVotes() + 1);
        participation[participationCount++] = new ElectionParticipation(p, voter);
        // Save the tally and participation together; restore memory if saving fails.
        if (save()) { System.out.println("Vote saved. Results will be available after voting closes."); }
        else {
            c.setVotes(c.getVotes() - 1);
            participation[--participationCount] = null;
            System.out.println("Vote was not saved. You may try again.");
        }
    }

    // Closes voting after confirmation and makes results available.
    private void close(Scanner input) {
        if (!managerRole()) { return; }
        Election e = readElection(input);
        if (e == null || !access.require(access.canManageClub(e.getClub().getId()))) { return; }
        if (!e.getStatus().equals("OPEN")) { System.out.println("Only an OPEN election can be closed."); return; }
        String confirmation = read(input, "Close voting permanently? Enter YES: ");
        if (confirmation == null || !confirmation.equals("YES")) { System.out.println("Closing cancelled."); return; }
        e.setStatus("CLOSED");
        if (save()) { System.out.println("Voting closed. Results are now available."); }
        else { e.setStatus("OPEN"); System.out.println("Voting was not closed."); }
    }

    // Displays closed-election totals and identifies winners or ties.
    private void results(Scanner input) {
        Election e = readElection(input);
        if (e == null || !access.require(canRead(e))) { return; }
        if (!e.getStatus().equals("CLOSED")) { System.out.println("Results are unavailable until voting closes."); return; }
        e.displayInfo();
        for (int i = 0; i < positionCount; i++) {
            ElectionPosition p = positions[i];
            if (p.getElection() != e) { continue; }
            System.out.println("Position: " + p.getName());
            int total = 0, highest = 0, leaders = 0;
            for (int j = 0; j < candidateCount; j++) {
                ElectionCandidate c = candidates[j];
                if (c.getPosition() == p) {
                    System.out.println(c.getId() + " - " + c.getStudent().getName() + " | Votes: " + c.getVotes());
                    total += c.getVotes();
                    highest = Math.max(highest, c.getVotes());
                }
            }
            System.out.println("Total votes: " + total);
            if (total == 0) { System.out.println("No votes. No winner."); continue; }
            for (int j = 0; j < candidateCount; j++) {
                if (candidates[j].getPosition() == p && candidates[j].getVotes() == highest) { leaders++; }
            }
            if (leaders > 1) { System.out.println("Tie. No single winner; a new election is needed to resolve it."); }
            for (int j = 0; j < candidateCount; j++) {
                ElectionCandidate c = candidates[j];
                if (c.getPosition() == p && c.getVotes() == highest) {
                    System.out.println((leaders == 1 ? "Winner: " : "Tied candidate: ") + c.getStudent().getName());
                }
            }
        }
    }
}

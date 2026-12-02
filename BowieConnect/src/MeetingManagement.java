// Project authors: Ange Maxime and Mbemba
import java.util.Scanner;

// Manages meeting schedules, agendas, attendance, and reports.
public class MeetingManagement {
    // Fixed-size storage; the count tracks used entries, not total capacity.
    private Meeting[] meetings = new Meeting[100];
    private int count;
    private MeetingAttendance[] attendance = new MeetingAttendance[1000];
    private int attendanceCount;
    private MeetingFile file = new MeetingFile();
    private MeetingAttendanceFile attendanceFile = new MeetingAttendanceFile();
    private ClubManagement clubs;
    private CampusLocationManagement locations;
    private StudentManagement students;
    private MembershipManagement memberships;
    private AccessControl access;
    private boolean dataLoaded;
    private ActivityManagement activities;

    // Loads stored records after the required related data is available.
    public MeetingManagement(ClubManagement clubs, CampusLocationManagement locations,
                             StudentManagement students, MembershipManagement memberships, AccessControl access, ActivityManagement activities) {
        this.clubs = clubs;
        this.locations = locations;
        this.students = students;
        this.memberships = memberships;
        this.access = access;
        this.activities = activities;
        if (!clubs.isDataLoaded() || !locations.isDataLoaded()
                || !students.isDataLoaded() || !memberships.isDataLoaded() || !activities.isDataLoaded()) { return; }
        int loaded = file.load(meetings, clubs, locations);
        if (loaded < 0) { return; }
        count = loaded;
        // Files must also agree with reservations stored in activities.txt.
        for (int i = 0; i < count; i++) {
            Meeting meeting = meetings[i];
            if (activities.hasConflict(meeting.getLocation().getId(), meeting.getDate(),
                    meeting.getStartTime(), meeting.getEndTime(), null)) {
                System.out.println("Meeting/activity reservation conflict: " + meeting.getId());
                return;
            }
        }
        loaded = attendanceFile.load(attendance, meetings, count, students);
        if (loaded < 0) { return; }
        attendanceCount = loaded;
        dataLoaded = true;
    }

    // Reports whether startup loading completed successfully.
    public boolean isDataLoaded() { return dataLoaded; }

    // Searches the used array entries; returns null if no match exists.
    public Meeting search(String id) {
        for (int i = 0; i < count; i++) {
            if (meetings[i].getId().equalsIgnoreCase(id)) { return meetings[i]; }
        }
        return null;
    }

    // Finds the largest reserved capacity for this room.
    public int requiredLocationCapacity(String locationId) {
        int required = 0;
        for (int i = 0; i < count; i++) {
            if (meetings[i].getLocation().getId().equalsIgnoreCase(locationId)) {
                required = Math.max(required, meetings[i].getCapacity());
            }
        }
        return required;
    }

    // Reads one input line; returns null when console input ends.
    private String read(Scanner input, String prompt) {
        System.out.print(prompt);
        return input.hasNextLine() ? input.nextLine().trim() : null;
    }

    // Rejects missing text and the separator used in TXT records.
    private boolean valid(String text) { return text != null && !text.isEmpty() && !text.contains("|"); }

    // Limits meeting changes to administrator or officer roles.
    private boolean mayWrite() {
        return access.require(dataLoaded && (access.isAdmin() || access.hasRole("OFFICER")));
    }

    // Checks review permission for the meeting club.
    private boolean canRead(Meeting meeting) { return access.canReviewClub(meeting.getClub().getId()); }

    // Checks for overlapping reservations, ignoring the record being edited.
    public boolean hasConflict(String locationId, String date, String start, String end, Meeting ignored) {
        for (int i = 0; i < count; i++) {
            // Check all clubs, not just the clubs visible to the current officer.
            if (meetings[i] != ignored && meetings[i].getLocation().getId().equalsIgnoreCase(locationId)
                    && meetings[i].overlaps(date, start, end)) { return true; }
        }
        return false;
    }

    // Counts only students marked PRESENT for this meeting.
    private int presentCount(Meeting meeting) {
        int present = 0;
        for (int i = 0; i < attendanceCount; i++) {
            if (attendance[i].getMeeting() == meeting && attendance[i].getStatus().equals("PRESENT")) { present++; }
        }
        return present;
    }

    // Repeats this menu and calls the method selected by the user.
    public void runMenu(Scanner input) {
        if (!access.require(dataLoaded && (access.isAdmin() || access.hasRole("OFFICER") || access.hasRole("MENTOR")))) { return; }
        while (true) {
            System.out.println("\n=== Club meetings ===\n1. Display authorized meetings\n2. Search meeting and report\n3. Display locations");
            if (access.isAdmin() || access.hasRole("OFFICER")) {
                System.out.println("4. Schedule a meeting\n5. Update schedule and agenda\n6. Record attendance\n7. Write meeting report");
            }
            System.out.println("0. Back");
            String choice = read(input, "Enter your choice: ");
            if (choice == null || choice.equals("0")) { return; }
            switch (choice) {
                case "1":
                    int visible = 0;
                    for (int i = 0; i < count; i++) {
                        if (canRead(meetings[i])) { meetings[i].displayInfo(); visible++; }
                    }
                    System.out.println("Authorized meetings: " + visible);
                    break;
                case "2": displayReport(input); break;
                case "3": locations.display(); break;
                case "4": editSchedule(input, false); break;
                case "5": editSchedule(input, true); break;
                case "6": recordAttendance(input); break;
                case "7": writeReport(input); break;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    // Checks both meeting and activity reservations before saving the schedule.
    private void editSchedule(Scanner input, boolean update) {
        if (!mayWrite()) { return; }
        if (!update && count == meetings.length) { System.out.println("The meeting array is full."); return; }
        String id = read(input, "Enter meeting ID: ");
        if (id == null) { return; }
        if (!valid(id)) { System.out.println("Invalid meeting ID."); return; }
        Meeting meeting = search(id);
        if (update && meeting == null) { System.out.println("Meeting not found."); return; }
        if (!update && meeting != null) { System.out.println("Duplicate meeting ID."); return; }
        Club club;
        if (update) { club = meeting.getClub(); }
        else {
            String clubId = read(input, "Enter club ID: ");
            if (clubId == null) { return; }
            club = clubs.searchClub(clubId);
            if (club == null) { System.out.println("Club not found."); return; }
        }
        if (!access.require(access.canManageClub(club.getId()))) { return; }
        String locationId = read(input, "Enter location ID: ");
        if (locationId == null) { return; }
        CampusLocation location = locations.search(locationId);
        if (location == null) { System.out.println("Location not found."); return; }
        String date = read(input, "Enter date (YYYY-MM-DD): ");
        if (date == null) { return; }
        if (!Activity.isValidDate(date)) { System.out.println("Invalid calendar date."); return; }
        String start = read(input, "Enter start time (HH:mm): ");
        if (start == null) { return; }
        String end = read(input, "Enter end time (HH:mm, same day): ");
        if (end == null) { return; }
        if (!Meeting.validTimes(start, end)) { System.out.println("Invalid times: end must be after start on the same day."); return; }
        if (hasConflict(locationId, date, start, end, meeting)
                || activities.hasConflict(locationId, date, start, end, null)) {
            System.out.println("This room is already reserved during that time."); return;
        }
        String text = read(input, "Enter meeting capacity: ");
        if (text == null) { return; }
        int capacity;
        try { capacity = Integer.parseInt(text); }
        catch (NumberFormatException exception) { System.out.println("Capacity must be a positive whole number."); return; }
        if (capacity <= 0 || capacity > location.getCapacity()
                || (update && capacity < presentCount(meeting))) {
            System.out.println("Invalid capacity: check room limit and recorded attendance."); return;
        }
        String agenda = read(input, "Enter agenda (one line): ");
        if (agenda == null) { return; }
        if (!valid(agenda)) { System.out.println("Agenda cannot be empty or contain |."); return; }
        if (!update) {
            meetings[count++] = new Meeting(id, club, location, date, start, end, capacity, agenda, "", "", "");
            if (file.save(meetings, count)) { System.out.println("Meeting scheduled and saved."); }
            else { meetings[--count] = null; System.out.println("Meeting was not added."); }
        } else {
            CampusLocation oldLocation = meeting.getLocation();
            String oldDate = meeting.getDate();
            String oldStart = meeting.getStartTime();
            String oldEnd = meeting.getEndTime();
            int oldCapacity = meeting.getCapacity();
            String oldAgenda = meeting.getAgenda();
            meeting.updateSchedule(location, date, start, end, capacity, agenda);
            if (file.save(meetings, count)) { System.out.println("Meeting updated and saved."); }
            else {
                meeting.updateSchedule(oldLocation, oldDate, oldStart, oldEnd, oldCapacity, oldAgenda);
                System.out.println("Meeting was not changed.");
            }
        }
    }

    // Checks authorization before saving a student attendance status.
    private void recordAttendance(Scanner input) {
        if (!mayWrite()) { return; }
        String meetingId = read(input, "Enter meeting ID: ");
        if (meetingId == null) { return; }
        Meeting meeting = search(meetingId);
        if (meeting == null) { System.out.println("Meeting not found."); return; }
        if (!access.require(access.canManageClub(meeting.getClub().getId()))) { return; }
        String studentId = read(input, "Enter student ID: ");
        if (studentId == null) { return; }
        Student student = students.searchStudent(studentId);
        if (student == null) { System.out.println("Student not found."); return; }
        int index = -1;
        for (int i = 0; i < attendanceCount; i++) {
            if (attendance[i].getMeeting() == meeting && attendance[i].getStudent() == student) { index = i; break; }
        }
        // Existing historical records can be corrected after the member leaves.
        if (index < 0 && memberships.searchMembership(studentId, meeting.getClub().getId()) == null) {
            System.out.println("This student is not a member of the meeting's club."); return;
        }
        String status = read(input, "Enter PRESENT or ABSENT: ");
        if (status == null) { return; }
        if (!MeetingAttendance.validStatus(status)) { System.out.println("Invalid attendance status."); return; }
        boolean wasPresent = index >= 0 && attendance[index].getStatus().equals("PRESENT");
        if (status.equals("PRESENT") && !wasPresent && presentCount(meeting) >= meeting.getCapacity()) {
            System.out.println("Meeting capacity reached."); return;
        }
        if (index < 0) {
            if (attendanceCount == attendance.length) { System.out.println("The meeting attendance array is full."); return; }
            attendance[attendanceCount++] = new MeetingAttendance(meeting, student, status);
            if (attendanceFile.save(attendance, attendanceCount)) { System.out.println("Meeting attendance saved."); }
            else { attendance[--attendanceCount] = null; System.out.println("Attendance was not added."); }
        } else {
            String oldStatus = attendance[index].getStatus();
            attendance[index].setStatus(status);
            if (attendanceFile.save(attendance, attendanceCount)) { System.out.println("Meeting attendance updated."); }
            else { attendance[index].setStatus(oldStatus); System.out.println("Attendance was not changed."); }
        }
    }

    // Saves the meeting summary, decisions, and action items.
    private void writeReport(Scanner input) {
        if (!mayWrite()) { return; }
        String id = read(input, "Enter meeting ID: ");
        if (id == null) { return; }
        Meeting meeting = search(id);
        if (meeting == null) { System.out.println("Meeting not found."); return; }
        if (!access.require(access.canManageClub(meeting.getClub().getId()))) { return; }
        String summary = read(input, "Enter discussion summary: ");
        if (summary == null) { return; }
        if (!valid(summary)) { System.out.println("Invalid summary."); return; }
        String decisions = read(input, "Enter decisions (None if applicable): ");
        if (decisions == null) { return; }
        if (!valid(decisions)) { System.out.println("Invalid decisions."); return; }
        String actions = read(input, "Enter action items (None if applicable): ");
        if (actions == null) { return; }
        if (!valid(actions)) { System.out.println("Invalid action items."); return; }
        String oldSummary = meeting.getSummary();
        String oldDecisions = meeting.getDecisions();
        String oldActions = meeting.getActionItems();
        meeting.updateReport(summary, decisions, actions);
        if (file.save(meetings, count)) { System.out.println("Meeting report saved."); }
        else {
            meeting.updateReport(oldSummary, oldDecisions, oldActions);
            System.out.println("Meeting report was not changed.");
        }
    }

    // Displays the meeting report and recorded attendance.
    private void displayReport(Scanner input) {
        String id = read(input, "Enter meeting ID: ");
        if (id == null) { return; }
        Meeting meeting = search(id);
        if (meeting == null) { System.out.println("Meeting not found."); return; }
        if (!access.require(canRead(meeting))) { return; }
        meeting.displayInfo();
        if (meeting.getSummary().isEmpty()) { System.out.println("Meeting report not written yet."); }
        else {
            System.out.println("Discussion summary: " + meeting.getSummary());
            System.out.println("Decisions: " + meeting.getDecisions());
            System.out.println("Action items: " + meeting.getActionItems());
        }
        int present = 0;
        int absent = 0;
        for (int i = 0; i < attendanceCount; i++) {
            if (attendance[i].getMeeting() == meeting) {
                Student student = attendance[i].getStudent();
                System.out.println(student.getId() + " - " + student.getName() + " | " + attendance[i].getStatus());
                if (attendance[i].getStatus().equals("PRESENT")) { present++; } else { absent++; }
            }
        }
        System.out.println("Recorded present: " + present + " | Recorded absent: " + absent);
        System.out.println("Members without an attendance record are not counted as absent.");
    }
}

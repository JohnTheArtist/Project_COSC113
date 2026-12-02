// Project authors: Ange Maxime and Mbemba
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

// Stores a club meeting, its agenda, schedule, and written report.
public class Meeting {
    private String id;
    private Club club;
    private CampusLocation location;
    private String date;
    private String startTime;
    private String endTime;
    private int capacity;
    private String agenda;
    private String summary;
    private String decisions;
    private String actionItems;

    // Initializes the fields of this new object.
    public Meeting(String id, Club club, CampusLocation location, String date,
                   String startTime, String endTime, int capacity, String agenda,
                   String summary, String decisions, String actionItems) {
        this.id = id;
        this.club = club;
        this.location = location;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.capacity = capacity;
        this.agenda = agenda;
        this.summary = summary;
        this.decisions = decisions;
        this.actionItems = actionItems;
    }

    // Getters give other classes access to the private field values.
    public String getId() { return id; }
    public Club getClub() { return club; }
    public CampusLocation getLocation() { return location; }
    public String getDate() { return date; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public int getCapacity() { return capacity; }
    public String getAgenda() { return agenda; }
    public String getSummary() { return summary; }
    public String getDecisions() { return decisions; }
    public String getActionItems() { return actionItems; }

    // Changes the reservation details while keeping the meeting ID and club.
    public void updateSchedule(CampusLocation location, String date, String startTime,
                               String endTime, int capacity, String agenda) {
        this.location = location;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.capacity = capacity;
        this.agenda = agenda;
    }

    // Stores the discussion summary, decisions, and follow-up actions.
    public void updateReport(String summary, String decisions, String actionItems) {
        this.summary = summary;
        this.decisions = decisions;
        this.actionItems = actionItems;
    }

    // Requires valid HH:mm times with the start before the end on the same day.
    public static boolean validTimes(String start, String end) {
        if (!start.matches("[0-9]{2}:[0-9]{2}") || !end.matches("[0-9]{2}:[0-9]{2}")) { return false; }
        try {
            return LocalTime.parse(start).isBefore(LocalTime.parse(end));
        } catch (DateTimeParseException exception) {
            return false;
        }
    }

    public boolean overlaps(String date, String start, String end) {
        // Adjacent reservations are allowed: one can start when another ends.
        return this.date.equals(date) && LocalTime.parse(start).isBefore(LocalTime.parse(endTime))
                && LocalTime.parse(end).isAfter(LocalTime.parse(startTime));
    }

    // Prints this object as readable console information.
    public void displayInfo() {
        System.out.println(id + " | " + club.getName() + " | " + location.getName()
                + " | " + date + " " + startTime + "-" + endTime + " | Capacity: " + capacity);
        System.out.println("Agenda: " + agenda);
    }
}

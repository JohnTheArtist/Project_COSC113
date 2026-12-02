// Project authors: Ange Maxime and Mbemba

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
        int startMinutes = timeInMinutes(start);
        int endMinutes = timeInMinutes(end);
        return startMinutes >= 0 && endMinutes >= 0 && startMinutes < endMinutes;
    }

    // Converts HH:mm into minutes after midnight, or -1 for invalid input.
    public static int timeInMinutes(String time) {
        if (time == null || time.length() != 5 || time.charAt(2) != ':') { return -1; }
        for (int i = 0; i < time.length(); i++) {
            if (i != 2 && (time.charAt(i) < '0' || time.charAt(i) > '9')) { return -1; }
        }
        int hours = Integer.parseInt(time.substring(0, 2));
        int minutes = Integer.parseInt(time.substring(3, 5));
        if (hours > 23 || minutes > 59) { return -1; }
        return hours * 60 + minutes;
    }

    public boolean overlaps(String date, String start, String end) {
        if (!this.date.equals(date) || !validTimes(start, end)
                || !validTimes(startTime, endTime)) { return false; }
        // Adjacent reservations are allowed: one can start when another ends.
        return timeInMinutes(start) < timeInMinutes(endTime)
                && timeInMinutes(end) > timeInMinutes(startTime);
    }

    // Prints this object as readable console information.
    public void displayInfo() {
        System.out.println(id + " | " + club.getName() + " | " + location.getName()
                + " | " + date + " " + startTime + "-" + endTime + " | Capacity: " + capacity);
        System.out.println("Agenda: " + agenda);
    }
}

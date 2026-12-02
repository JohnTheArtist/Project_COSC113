// Project authors: Ange Maxime and Mbemba
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

// Stores a club activity, its room, schedule, and participant limit.
public class Activity {
    private String id;
    private Club club;
    private String title;
    private String date;
    private CampusLocation location;
    private int capacity;
    private String startTime;
    private String endTime;

    // Initializes the fields of this new object.
    public Activity(String id, Club club, String title, String date, CampusLocation location,
                    int capacity, String startTime, String endTime) {
        this.id = id;
        this.club = club;
        this.title = title;
        this.date = date;
        this.location = location;
        this.capacity = capacity;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    // Getters give other classes access to the private field values.
    public String getId() { return id; }
    public Club getClub() { return club; }
    public String getTitle() { return title; }
    public String getDate() { return date; }
    public CampusLocation getLocation() { return location; }
    public int getCapacity() { return capacity; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }

    // Updates the existing activity so registrations keep the same object reference.
    public void updateDetails(String title, String date, CampusLocation location,
                              int capacity, String startTime, String endTime) {
        this.title = title;
        this.date = date;
        this.location = location;
        this.capacity = capacity;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    // Checks both the date format and whether the calendar date exists.
    public static boolean isValidDate(String date) {
        if (!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) { return false; }
        try {
            LocalDate.parse(date);
            return true;
        } catch (DateTimeParseException exception) {
            return false;
        }
    }

    public boolean overlaps(String date, String start, String end) {
        // Use the same interval rule as meetings; adjacent slots are allowed.
        return this.date.equals(date) && LocalTime.parse(start).isBefore(LocalTime.parse(endTime))
                && LocalTime.parse(end).isAfter(LocalTime.parse(startTime));
    }

    // Prints this object as readable console information.
    public void displayInfo() {
        System.out.println(id + " - " + title + " | " + club.getName()
                + " | " + date + " " + startTime + "-" + endTime
                + " | " + location.getId() + " - " + location.getName() + " | Capacity: " + capacity);
    }
}

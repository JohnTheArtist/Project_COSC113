// Project authors: Ange Maxime and Mbemba
import java.time.LocalDate;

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
        if (date == null || date.length() != 10) { return false; }
        if (date.charAt(4) != '-' || date.charAt(7) != '-') { return false; }
        // All remaining characters must be digits.
        for (int i = 0; i < date.length(); i++) {
            if (i != 4 && i != 7) {
                if (date.charAt(i) < '0' || date.charAt(i) > '9') { return false; }
            }
        }
        int year = Integer.parseInt(date.substring(0, 4));
        int month = Integer.parseInt(date.substring(5, 7));
        int day = Integer.parseInt(date.substring(8, 10));
        if (month < 1 || month > 12) { return false; }
        int[] daysInMonth = {31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
        // February has 29 days in a leap year.
        if (year % 400 == 0 || (year % 4 == 0 && year % 100 != 0)) {
            daysInMonth[1] = 29;
        }
        return day >= 1 && day <= daysInMonth[month - 1];
    }

    // Only the current computer date comes from the library; validation above is manual.
    public static String today() {
        return LocalDate.now().toString();
    }

    public boolean overlaps(String date, String start, String end) {
        if (!this.date.equals(date) || !Meeting.validTimes(start, end)
                || !Meeting.validTimes(startTime, endTime)) { return false; }
        // Strict comparisons allow one reservation to start when another ends.
        return Meeting.timeInMinutes(start) < Meeting.timeInMinutes(endTime)
                && Meeting.timeInMinutes(end) > Meeting.timeInMinutes(startTime);
    }

    // Prints this object as readable console information.
    public void displayInfo() {
        System.out.println(id + " - " + title + " | " + club.getName()
                + " | " + date + " " + startTime + "-" + endTime
                + " | " + location.getId() + " - " + location.getName() + " | Capacity: " + capacity);
    }
}

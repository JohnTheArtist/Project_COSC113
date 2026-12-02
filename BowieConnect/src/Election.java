// Project authors: Ange Maxime and Mbemba
// Stores an election and its DRAFT, OPEN, or CLOSED state.
public class Election {
    private String id;
    private Club club;
    private String title;
    private String status;

    // Initializes the fields of this new object.
    public Election(String id, Club club, String title, String status) {
        this.id = id;
        this.club = club;
        this.title = title;
        this.status = status;
    }
    // Getters give other classes access to the private field values.
    public String getId() { return id; }
    public Club getClub() { return club; }
    public String getTitle() { return title; }
    public String getStatus() { return status; }
    // Setters change these values after checks in the management class.
    public void setTitle(String title) { this.title = title; }
    public void setStatus(String status) { this.status = status; }
    // Accepts only the status values supported by this class.
    public static boolean validStatus(String status) {
        return status.equals("DRAFT") || status.equals("OPEN") || status.equals("CLOSED");
    }
    // Prints this object as readable console information.
    public void displayInfo() {
        System.out.println(id + " | " + club.getName() + " | " + title + " | " + status);
    }
}

// Project authors: Ange Maxime and Mbemba
// Stores a mentor recommendation with its club, author, and creation date.
public class MentorFeedback {
    private String id;
    private Club club;
    private Faculty author;
    private String date;
    private String comment;

    // Initializes the fields of this new object.
    public MentorFeedback(String id, Club club, Faculty author, String date, String comment) {
        this.id = id;
        this.club = club;
        this.author = author;
        this.date = date;
        this.comment = comment;
    }

    // Getters give other classes access to the private field values.
    public String getId() { return id; }
    public Club getClub() { return club; }
    public Faculty getAuthor() { return author; }
    public String getDate() { return date; }
    public String getComment() { return comment; }
    // Setters change these values after checks in the management class.
    public void setComment(String comment) { this.comment = comment; }

    // Prints this object as readable console information.
    public void displayInfo() {
        System.out.println(id + " | " + club.getId() + " - " + club.getName()
                + " | Author: " + author.getId() + " - " + author.getName() + " | Created: " + date);
        System.out.println("Recommendation: " + comment);
    }
}

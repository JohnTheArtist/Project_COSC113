// Project authors: Ange Maxime and Mbemba
// Links an officer or mentor account to an assigned club.
public class ClubAssignment {
    private User user;
    private Club club;

    // Initializes the fields of this new object.
    public ClubAssignment(User user, Club club) {
        this.user = user;
        this.club = club;
    }

    // Getters give other classes access to the private field values.
    public User getUser() { return user; }
    public Club getClub() { return club; }
}

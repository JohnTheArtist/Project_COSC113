// Project authors: Ange Maxime and Mbemba
// Links one student to a club they belong to.
public class Membership {
    // One membership connects an existing student to an existing club.
    private Student student;
    private Club club;

    // Initializes the fields of this new object.
    public Membership(Student student, Club club) {
        this.student = student;
        this.club = club;
    }

    // Getters give other classes access to the private field values.
    public Student getStudent() {
        return student;
    }

    public Club getClub() {
        return club;
    }
}

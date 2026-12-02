// Project authors: Ange Maxime and Mbemba
// Links a candidate to a position and stores their total votes.
public class ElectionCandidate {
    private String id;
    private ElectionPosition position;
    private Student student;
    private int votes;
    // Initializes the fields of this new object.
    public ElectionCandidate(String id, ElectionPosition position, Student student, int votes) {
        this.id = id;
        this.position = position;
        this.student = student;
        this.votes = votes;
    }
    // Getters give other classes access to the private field values.
    public String getId() { return id; }
    public ElectionPosition getPosition() { return position; }
    public Student getStudent() { return student; }
    public int getVotes() { return votes; }
    // Setters change these values after checks in the management class.
    public void setVotes(int votes) { this.votes = votes; }
}

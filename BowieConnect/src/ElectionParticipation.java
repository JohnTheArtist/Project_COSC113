// Project authors: Ange Maxime and Mbemba
// Records that a student voted for a position, without storing their choice.
public class ElectionParticipation {
    private ElectionPosition position;
    private Student student;
    // Record who has voted, but never link a voter to a chosen candidate.
    public ElectionParticipation(ElectionPosition position, Student student) {
        this.position = position;
        this.student = student;
    }
    // Getters give other classes access to the private field values.
    public ElectionPosition getPosition() { return position; }
    public Student getStudent() { return student; }
}

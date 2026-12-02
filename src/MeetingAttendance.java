// Project authors: Ange Maxime and Mbemba
// Records whether a student was present or absent at a meeting.
public class MeetingAttendance {
    private Meeting meeting;
    private Student student;
    private String status;

    // Initializes the fields of this new object.
    public MeetingAttendance(Meeting meeting, Student student, String status) {
        this.meeting = meeting;
        this.student = student;
        this.status = status;
    }

    // Getters give other classes access to the private field values.
    public Meeting getMeeting() { return meeting; }
    public Student getStudent() { return student; }
    public String getStatus() { return status; }
    // Setters change these values after checks in the management class.
    public void setStatus(String status) { this.status = status; }

    // Accepts only the status values supported by this class.
    public static boolean validStatus(String status) {
        return status.equals("PRESENT") || status.equals("ABSENT");
    }
}

// Project authors: Ange Maxime and Mbemba
// Links a student to an activity and stores their attendance status.
public class ActivityRegistration {
    private Student student;
    private Activity activity;
    private String status;

    // Initializes the fields of this new object.
    public ActivityRegistration(Student student, Activity activity, String status) {
        this.student = student;
        this.activity = activity;
        this.status = status;
    }

    // Getters give other classes access to the private field values.
    public Student getStudent() { return student; }
    public Activity getActivity() { return activity; }
    public String getStatus() { return status; }
    // Setters change these values after checks in the management class.
    public void setStatus(String status) { this.status = status; }

    // Accepts only the status values supported by this class.
    public static boolean isValidStatus(String status) {
        return status.equals("REGISTERED") || status.equals("PRESENT") || status.equals("ABSENT");
    }
}

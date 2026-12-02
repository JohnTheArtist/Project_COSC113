// Project authors: Ange Maxime and Mbemba
// Stores login details, a role, and the linked student or faculty ID.
public class User {
    private String username;
    private String password;
    private String role;
    private String personId;

    // Initializes the fields of this new object.
    public User(String username, String password, String role, String personId) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.personId = personId;
    }

    // Getters give other classes access to the private field values.
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getRole() { return role; }
    public String getPersonId() { return personId; }
    // Setters change these values after checks in the management class.
    public void setRole(String role) { this.role = role; }
    public void setPassword(String password) { this.password = password; }

    // Checks whether the user has the requested role.
    public boolean hasRole(String expected) { return role.equals(expected); }

    // Accepts only the four roles supported by the application.
    public static boolean isValidRole(String role) {
        return role.equals("ADMIN") || role.equals("MENTOR")
                || role.equals("OFFICER") || role.equals("MEMBER");
    }

    // Prints this object as readable console information.
    public void displayInfo() {
        // Never display passwords in the account list.
        System.out.println(username + " | " + role + " | " + personId);
    }
}

// Project authors: Ange Maxime and Mbemba
// Checks what the signed-in user may do based on roles and club assignments.
public class AccessControl {
    private User currentUser;
    private AccountManagement accounts;

    // Keeps the account manager used to check club assignments.
    public AccessControl(AccountManagement accounts) { this.accounts = accounts; }
    // Sets the logged-in user; null clears the session on logout.
    public void setCurrentUser(User user) { currentUser = user; }
    public User getCurrentUser() { return currentUser; }
    public boolean isAdmin() { return hasRole("ADMIN"); }
    // Checks whether the user has the requested role.
    public boolean hasRole(String role) {
        return currentUser != null && currentUser.hasRole(role);
    }

    // Allows administrators and officers assigned to this club to manage it.
    public boolean canManageClub(String clubId) {
        return isAdmin() || (hasRole("OFFICER")
                && accounts.isAssigned(currentUser.getUsername(), clubId));
    }

    // Also allows the assigned mentors to review this club.
    public boolean canReviewClub(String clubId) {
        return canManageClub(clubId) || (hasRole("MENTOR")
                && accounts.isAssigned(currentUser.getUsername(), clubId));
    }

    // Checks that a student action uses the signed-in account identity.
    public boolean isOwnStudent(String studentId) {
        return (hasRole("MEMBER") || hasRole("OFFICER"))
                && currentUser.getPersonId().equalsIgnoreCase(studentId);
    }

    // Checks whether a student still holds an officer assignment.
    public boolean isAssignedOfficer(String studentId, String clubId) {
        return accounts.isAssignedOfficer(studentId, clubId);
    }

    // Displays an access-denied message when a permission check fails.
    public boolean require(boolean allowed) {
        if (!allowed) { System.out.println("Access denied."); }
        return allowed;
    }
}

public class AccessManager {
    Boolean admin, faculty, officer, member;


    public String IdentifyRole(String username) {
        String role = null;

        for (int i = 0; i < Preload.UserList.size(); i++) {
            if (Preload.UserList.get(i).username.equals(username)) {
                role = Preload.UserList.get(i).role;
                return role;
            }

        }
        return role;
    }

    public void IdentifyAccess(String role) {


        switch (role) {
            case "ADMIN" -> {

            }

            case "FACULTY" -> {


            }

            case "OFFICER" -> {


            }

            default -> {

            }
        }
    }
}

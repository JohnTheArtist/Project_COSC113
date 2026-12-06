public class AccessManager {
    Boolean admin, faculty, officer, member;



    public static int IdentifyUser(String username) {
        int UserNumber;

        for (int i = 0; i < Preload.UserList.size(); i++) {
            if (Preload.UserList.get(i).username.equals(username)) {
                UserNumber = i;
                return UserNumber;
            }

        }
        return -1;
    }

    static public String IdentifyRole(String username) {
        String role = null;

        int i = AccessManager.IdentifyUser(username);
        role = Preload.UserList.get(i).role;
        return role;



//        for (int i = 0; i < Preload.UserList.size(); i++) {
//            if (Preload.UserList.get(i).username.equals(username)) {
//                role = Preload.UserList.get(i).role;
//                return role;
//            }
//
//        }
//        return role;
    }

//    public static String IdentifyAccess(String role) {
//
//        switch (role) {
//            case "ADMIN" -> {
//                text = "You are admin!";
//                return text;
//
//            }
//
//            case "FACULTY" -> {
//                text = "You are Faculty!";
//                return text;
//            }
//
//            case "OFFICER" -> {
//                text = "You are Officer!";
//                return text;
//            }
//
//            default -> {
//                text = "You are user!";
//                return text;
//            }
//        }
//    }
}

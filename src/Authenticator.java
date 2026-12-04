public class Authenticator {




    static public boolean AuthenticateLogin(String username, String password){
        boolean login = false;
        boolean Usernametrue = AuthenticateUsername(username);
        boolean Passwordtrue =AuthenticatePassword(password);
        if (Usernametrue && Passwordtrue){
            login = true;
            return login;
        }
        return login;
    }


    static public boolean AuthenticateUsername(String username){
        boolean usernametrue = false;
        for (int i = 0; i < Preload.UserList.size(); i++){
            if (Preload.UserList.get(i).username.equals(username) ){
                usernametrue = true;
                System.out.println("Username found!");
                return usernametrue;

            }


        }
        System.out.println("Username not found!");
        return usernametrue;
    }


    static public boolean AuthenticatePassword(String password){
        boolean passwordtrue = false;
        for (int i = 0; i < Preload.UserList.size(); i++){
            if (Preload.UserList.get(i).password.equals(password) ){
                passwordtrue = true;
                System.out.println("password found!");
                return passwordtrue;

            }


        }
        System.out.println("password not found!");
        return passwordtrue;

    }


}

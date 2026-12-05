import java.util.ArrayList;

public class User {
    String first_name;
    String last_name;
    String username;
    String password;
    String role;
    String[] clubs;



    public User(String username, String password, String first_name, String last_name){
        this.username = username;
        this.first_name = first_name;
        this.last_name = last_name;
        this.password = password;






    }


    public User(String username, String password, String role){
        this.role = role;
        this.username = username;
        this.password = password;






    }

//    public User(){
//
//    }



}

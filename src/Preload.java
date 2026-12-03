import java.io.*;
import java.util.ArrayList;

public class Preload {

    static ArrayList<User> UserList = new ArrayList<>();
    static ArrayList<Admin> AdminList = new ArrayList<>();
    static public void Load() {

//        User James = new User("ames123", "Wud111", "Cameron", "James");
//        User Corn = new User("Tmes123", "Tut111", "Pameron", "Bames");
//        UserList.add(James);
//        UserList.add(Corn);
//        while (!UserList.isEmpty()) {
//            WriteUser();
//
//
//
//        }



    }

    static public void WriteUser(){
            try {
                BufferedWriter writer = new BufferedWriter(new FileWriter("UserList.txt"));
                for (int i = 0;i != UserList.size(); i++){
                    System.out.println("writing user: " + i);
                    User user = UserList.get(i);
                    writer.write(user.username + "," + user.password + "," + user.first_name + "," + user.last_name);
                    writer.newLine();
                }
                writer.close();
            }
            catch (IOException e) {

                }




    }

    static public void ReadUser(){
        try{

            BufferedReader reader = new BufferedReader(new FileReader("UserList.txt"));
            int i = 0;
            String line;
            while((line = reader.readLine()) != null){
                String[] parts = line.split(",");

                User user = new User(parts[0], parts[1], parts[2], parts[3]);
                UserList.add(user);
                System.out.println("successfully read users: " + i);
                i++;
            }

        } catch (FileNotFoundException e) {
            System.out.println("FileNotFound Exception found");
        } catch (IOException e) {
            System.out.println("IO Exception found");
        }
    }


    static public void ReadAdmin(){
        try{

            BufferedReader reader = new BufferedReader(new FileReader("AdminList.txt"));
            int i = 0;
            String line;
            while((line = reader.readLine()) != null){
                String[] parts = line.split(",");

                Admin admin = new Admin(parts[0], parts[1], parts[2], parts[3]);
                AdminList.add(admin);
                System.out.println("successfully read Admin: " + i);
                i++;
            }

        } catch (FileNotFoundException e) {
            System.out.println("FileNotFound Exception found in AdminList Read");
        } catch (IOException e) {
            System.out.println("IO Exception found in AdminList Read");
        }
    }

}

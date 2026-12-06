import java.io.*;
import java.util.ArrayList;

public class Preload {

    static ArrayList<User> UserList = new ArrayList<>();
    static ArrayList<Clubs> ClubList = new ArrayList();
//    static ArrayList<Admin> AdminList = new ArrayList<>();
//    static ArrayList<Faculty> FacultyList = new ArrayList<>();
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

    static public void WriteClubs(){
        try {
            BufferedWriter writer = new BufferedWriter(new FileWriter("ClubList.txt"));
            for (int i = 0;i != ClubList.size(); i++){
                System.out.println("writing Club: " + i);
                Clubs clubs = ClubList.get(i);
                writer.write(clubs.name + ":");
                for (int j = 0; j < clubs.members.length; j++){
                    writer.write(clubs.members[j]);
                    if (j != clubs.members.length - 1){
                        writer.write(",");
                    }
                }
                writer.newLine();
            }
            writer.close();
        }
        catch (IOException e) {

            e.printStackTrace();

        }




    }

    static public void WriteUser(){
            try {
                BufferedWriter writer = new BufferedWriter(new FileWriter("UserList.txt"));
                for (int i = 0;i != UserList.size(); i++){
                    System.out.println("writing user: " + i);
                    User user = UserList.get(i);
                    writer.write(user.username + "," + user.password + "," + user.role);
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

                User user = new User(parts[0], parts[1], parts[2]);
                UserList.add(user);
                System.out.println("successfully read users: " + i);
                System.out.println("User: " + user.username + "\n" + "Role: " + user.role);
                i++;
            }

        } catch (FileNotFoundException e) {
            System.out.println("FileNotFound Exception found");
        } catch (IOException e) {
            System.out.println("IO Exception found");
        }
    }

    static public void ReadClubs(){
        try{

            BufferedReader reader = new BufferedReader(new FileReader("ClubList.txt"));
            int i = 0;
            String line;
            while((line = reader.readLine()) != null){
                String[] parts = line.split(":");

                Clubs clubs = new Clubs(parts[0]);
                ClubList.add(clubs);

                String[] members = parts[1].split(",");
                clubs.members = members;
                System.out.println("Club name: " + clubs.name + "\n");
                for (int j=0; j < clubs.members.length; j++ ){

                    System.out.println("members name: " + clubs.members[j] + "\n");

                }



                i++;
            }

        } catch (FileNotFoundException e) {
            System.out.println("FileNotFound Exception found");
        } catch (IOException e) {
            System.out.println("IO Exception found");
        }
    }


}

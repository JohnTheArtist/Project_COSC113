import javax.swing.*;
import java.awt.event.ActionEvent;

public class ClubListings extends Window {
String username, role;


    ClubListings(String username, String role) {


        this.role = role;
        this.username = username;


        JLabel usergreetings = new JLabel(" Hello " + username + "!");


        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setVisible(true);
        panel.add(usergreetings);
        for (int i = 0; i < Preload.ClubList.size(); i++){
            String name = Preload.ClubList.get(i).name;
            JButton club = new JButton(name);
            club.addActionListener(e -> CreateRegistry(name));
            panel.add(club);
        }


        ShowWindow();

    }

    private void CreateRegistry(String name){

        Registry registry = new Registry(username, role, name);
        frame.dispose();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == goback) {

            Dashboard Dashboard = new Dashboard(username, role);
            frame.dispose();


        }

    }

}

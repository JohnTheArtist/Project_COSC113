import javax.swing.*;
import java.awt.event.ActionEvent;

public class Dashboard extends Window{
    JButton viewclubs = new JButton("view clubs");
    String username, role;

    Dashboard(String username, String role){

        this.username = username;
        this.role = role;

        JLabel usergreetings = new JLabel(" Hello " + username + "!");

        viewclubs.addActionListener(this);
        goback.setVisible(false);

        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setVisible(true);
        panel.add(usergreetings);
        panel.add(viewclubs);

        ShowWindow();

    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == viewclubs) {

            ClubListings clubListings = new ClubListings(username, role);
            frame.dispose();


        }
    }

}



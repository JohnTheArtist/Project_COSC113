import javax.swing.*;
import java.awt.event.ActionEvent;

public class Registry extends Window{
String username, role, name;
    Registry(String username, String role, String name){

        this.role = role;
        this.username = username;
        this.name = name;

        JLabel usergreetings = new JLabel(" Hello " + username + "!");
        JButton edit = new JButton("Edit registry");
        edit.addActionListener(e -> createEditReg());

        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setVisible(true);

        if (role.equals("ADMIN") || role.equals("FACULTY")) {

            panel.add(edit);

        }
        panel.add(usergreetings);

        for (int i = 0; i < Preload.ClubList.size(); i++ ){

            if (Preload.ClubList.get(i).name.equals(name) ){
                for (int j = 0; j < Preload.ClubList.get(i).members.length; j++ ){

                    String Membername = Preload.ClubList.get(i).members[j];
                    JTextField text = new JTextField(Membername);
                    text.setEditable(false);
                    panel.add(text);

                }

            }

        }


        ShowWindow();
    }
    private void createEditReg(){
        EditRegistry editreg = new EditRegistry(username, role, name);
        frame.dispose();
    }
    @Override
    public void actionPerformed(ActionEvent e) {


        if (e.getSource() == goback) {

            ClubListings editRegistry = new ClubListings(username, role);
            frame.dispose();


        }

    }

}



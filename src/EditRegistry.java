import javax.swing.*;
import java.awt.event.ActionEvent;

public class EditRegistry extends Window{
    String role, username, name;


    EditRegistry(String username, String role, String name){


        this.role = role;
        this.username = username;
        this.name = name;

        JLabel usergreetings = new JLabel(" Hello " + username + "!");


        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setVisible(true);
        panel.add(usergreetings);

        for (int i = 0; i < Preload.ClubList.size(); i++ ){

            if (Preload.ClubList.get(i).name.equals(name) ){
                for (int j = 0; j < Preload.ClubList.get(i).members.length; j++ ){

                    String Membername = Preload.ClubList.get(i).members[j];
                    JButton button = new JButton(Membername);
                    int MemberIndex = j;
                    button.addActionListener(e -> EditMember(MemberIndex));
                    panel.add(button);

                }

            }

        }
        ShowWindow();


    }

    private void EditMember(int member){
        EditMember editMember = new EditMember(username, role, name, member);
        frame.dispose();
    }

    @Override
    public void actionPerformed(ActionEvent e) {


        if (e.getSource() == goback) {

            Registry reg = new Registry(username, role, name);
            frame.dispose();


        }

    }
}

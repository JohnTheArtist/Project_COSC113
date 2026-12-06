import javax.swing.*;
import java.awt.*;

public class EditMember extends Window {
String username, role, name;
int membernumber;
    EditMember(String username, String role, String name, int membernumber){
        this.username = username;
        this.role = role;
        this.name = name;
        this.membernumber = membernumber;
        JLabel label = new JLabel("Delete?");
        label.setAlignmentX(Component.CENTER_ALIGNMENT);


        JButton yes, no;
        yes = new JButton("Yes");
        no = new JButton("No");
        yes.setAlignmentX(Component.CENTER_ALIGNMENT);
        no.setAlignmentX(Component.CENTER_ALIGNMENT);

        yes.addActionListener(e -> yes());
        no.addActionListener(e -> no());


        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setVisible(true);
        goback.setVisible(false);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(250, 150);
        frame.setLocationRelativeTo(null);
        panel.add(label);
        panel.add(yes);
        panel.add(no);
        ShowWindow();
    }

   void yes(){
       for (int i = 0; i < Preload.ClubList.size(); i++){
           if (Preload.ClubList.get(i).name.equals(name)) {
                String OldList[] = Preload.ClubList.get(i).members;
                String NewList[] = new String[OldList.length - 1];
               for (int k = 0, n = 0; k < OldList.length; k++) {
                   if (k != membernumber) {
                       NewList[n] = OldList[k];
                       n++;
                   }
               }


               Preload.ClubList.get(i).members = NewList;  // actually apply the change
               Preload.WriteClubs();
               break;

           }

       }
       frame.dispose();
       new EditRegistry(username, role, name);
    }

    void no(){
        frame.dispose();
        new EditRegistry(username, role, name);
    }

}

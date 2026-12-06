import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.*;

public class LoginPage extends JFrame implements ActionListener {

    private String username,password, role;
    JButton button;
    JTextField textField;
    JTextField PassField;
    JLabel loginlabel;
    Dimension fieldSize = new Dimension(250, 40);

    LoginPage() {
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.setTitle("Login Page");

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

//        this.setSize(500, 500);
//        this.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 10));

        button = new JButton("Submit");
        button.addActionListener(this);
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
//        button.setBounds(450,175,100,25);

        loginlabel = new JLabel();
//        loginlabel.setBounds(400, 10, 500, 55);
        loginlabel.setText("Please enter username and password.");
        loginlabel.setForeground(new Color(0, 0, 0));
        loginlabel.setFont(new Font("serif", Font.PLAIN, 15));
        loginlabel.setAlignmentX(Component.CENTER_ALIGNMENT);
//        loginlabel.setLayout( new FlowLayout(FlowLayout.CENTER, 5, 10));




        textField = new JTextField();
        textField.setPreferredSize(fieldSize);
//        textField.setBounds(400, 50, 250, 40);
        textField.setFont(new Font("serif", Font.PLAIN, 35));
        textField.setForeground(new Color(0,0,0));
        textField.setBackground(Color.white);
        textField.setCaretColor(Color.black);
        textField.setText("");
        textField.setMinimumSize(fieldSize);
        textField.setMaximumSize(fieldSize);
        textField.setEditable(true);
        textField.setAlignmentX(Component.CENTER_ALIGNMENT);
//        textField.setLayout( new FlowLayout(FlowLayout.CENTER, 10, 10));

        PassField = new JTextField();
        PassField.setPreferredSize(fieldSize);
//        PassField.setBounds(400, 100, 250, 40);
        PassField.setFont(new Font("serif", Font.PLAIN, 35));
        PassField.setForeground(new Color(0,0,0));
        PassField.setBackground(Color.white);
        PassField.setCaretColor(Color.black);
        PassField.setText("");
        PassField.setMinimumSize(fieldSize);
        PassField.setMaximumSize(fieldSize);
        PassField.setEditable(true);
        PassField.setAlignmentX(Component.CENTER_ALIGNMENT);

//        textField.setLayout( new FlowLayout(FlowLayout.CENTER, 15, 10));

        panel.add(loginlabel);
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(textField);
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(PassField);
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(button);

//        this.add(button);
//        this.add(textField);
//        this.add(PassField);
//        this.add(loginlabel);
        this.add(panel);
        this.pack();
        this.setLocationRelativeTo(null);
        this.setSize(800,300);
        this.setMinimumSize(new Dimension(700, 300));
        this.setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == button) {
            System.out.println(textField.getText());
            username = textField.getText();
            password = PassField.getText();
            role = AccessManager.IdentifyRole(username);

            if (Authenticator.AuthenticateLogin(username,password) == true){
                button.setEnabled(false);
                textField.setEditable(false);
                PassField.setEditable(false);
                this.dispose();
                Dashboard Dashboard = new Dashboard(username, role);

            }



        }
    }

//    public String GetUsername(){
//        return username;
//    }
}

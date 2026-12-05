import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JLabel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JTextField;

public class LoginPage extends JFrame implements ActionListener {

    private String username,password;
    JButton button;
    JTextField textField;
    JTextField PassField;
    JLabel loginlabel;

    LoginPage() {
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.setLayout(null);

        button = new JButton("Submit");
        button.addActionListener(this);
        button.setBounds(450,175,100,25);

        loginlabel = new JLabel();
        loginlabel.setBounds(400, 10, 500, 55);
        loginlabel.setText("Please enter username and password.");
        loginlabel.setForeground(new Color(0, 0, 0));
        loginlabel.setFont(new Font("serif", Font.PLAIN, 15));




        textField = new JTextField();
        textField.setPreferredSize(new Dimension(250, 40));
        textField.setBounds(400, 50, 250, 40);
        textField.setFont(new Font("serif", Font.PLAIN, 35));
        textField.setForeground(new Color(0,0,0));
        textField.setBackground(Color.white);
        textField.setCaretColor(Color.black);
        textField.setText("");
        textField.setEditable(true);

        PassField = new JTextField();
        PassField.setPreferredSize(new Dimension(250, 40));
        PassField.setBounds(400, 100, 250, 40);
        PassField.setFont(new Font("serif", Font.PLAIN, 35));
        PassField.setForeground(new Color(0,0,0));
        PassField.setBackground(Color.white);
        PassField.setCaretColor(Color.black);
        PassField.setText("");
        PassField.setEditable(true);


        this.add(button);
        this.add(textField);
        this.add(PassField);
        this.add(loginlabel);
        this.setSize(800,200);
        this.setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == button) {
            System.out.println(textField.getText());
            username = textField.getText();
            password = PassField.getText();

            if (Authenticator.AuthenticateLogin(username,password) == true){
                button.setEnabled(false);
                textField.setEditable(false);
                PassField.setEditable(false);
                this.dispose();
                Dashboard myWindow = new Dashboard(username);

            }



        }
    }

//    public String GetUsername(){
//        return username;
//    }
}

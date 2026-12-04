import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JTextField;

public class MyTextField extends JFrame implements ActionListener {

    private String username,password;
    JButton button;
    JTextField textField;
    JTextField PassField;

    MyTextField() {
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.setLayout(new FlowLayout());

        button = new JButton("Submit");
        button.addActionListener(this);
        button.setBounds(10,80,10,10);

        textField = new JTextField();
        textField.setPreferredSize(new Dimension(250, 40));
        textField.setBounds(10, 10, 10, 10);
        textField.setFont(new Font("Consolas", Font.PLAIN, 35));
        textField.setForeground(new Color(0x00FF00));
        textField.setBackground(Color.black);
        textField.setCaretColor(Color.white);
        textField.setText("username");
        textField.setEditable(true);

        PassField = new JTextField();
        PassField.setPreferredSize(new Dimension(250, 40));
        PassField.setBounds(10, 45, 10, 10);
        PassField.setFont(new Font("Consolas", Font.PLAIN, 35));
        PassField.setForeground(new Color(0x00FF00));
        PassField.setBackground(Color.black);
        PassField.setCaretColor(Color.white);
        PassField.setText("password");
        PassField.setEditable(true);


        this.add(button);
        this.add(textField);
        this.add(PassField);
        this.pack();
        this.setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        String username;
        if (e.getSource() == button) {
            System.out.println(textField.getText());
            username = textField.getText();
            if (Authenticator.AuthenticateUsername(username) == true){
                button.setEnabled(false);
                textField.setEditable(false);
            }



        }
    }

//    public String GetUsername(){
//        return username;
//    }
}


import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.*;

public class Window implements ActionListener {
//    static String text;
    JFrame frame = new JFrame();
    JButton goback = new JButton("return");
    JPanel panel = new JPanel();

    Window() {
        System.out.println("parent constructor ran");
        frame.setLayout(new BorderLayout());

        // bottom strip with the button pinned to the left
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        goback.addActionListener(this);
        bottomBar.add(goback);

        frame.add(panel, BorderLayout.CENTER);
        frame.add(bottomBar, BorderLayout.SOUTH);

        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(420, 450);
        frame.setLocationRelativeTo(null);
    }



//    public static String IdentifyAccess(String role) {
//
//        switch (role) {
//            case "ADMIN" -> {
//                text = "You are admin!";
//                return text;
//
//            }
//
//            case "FACULTY" -> {
//                text = "You are Faculty!";
//                return text;
//            }
//
//            case "OFFICER" -> {
//                text = "You are Officer!";
//                return text;
//            }
//
//            default -> {
//                text = "You are user!";
//                return text;
//            }
//        }
//    }
    protected void ShowWindow(){
        frame.setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == goback) {




        }
    }
}

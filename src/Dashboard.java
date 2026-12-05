
import java.awt.Font;
import javax.swing.JFrame;
import javax.swing.JLabel;

public class Dashboard {
    static String text;
    JFrame frame = new JFrame();

    Dashboard(String username) {
        String role = AccessManager.IdentifyRole(username);
        Dashboard.IdentifyAccess(role);

        JLabel label = new JLabel(text);
        label.setBounds(0, 0, 400, 50);
        label.setFont(new Font(null, Font.PLAIN, 15));

        frame.add(label);

        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(420, 420);
        frame.setLayout(null);
        frame.setVisible(true);
    }

    public static String IdentifyAccess(String role) {

        switch (role) {
            case "ADMIN" -> {
                text = "You are admin!";
                return text;

            }

            case "FACULTY" -> {
                text = "You are Faculty!";
                return text;
            }

            case "OFFICER" -> {
                text = "You are Officer!";
                return text;
            }

            default -> {
                text = "You are user!";
                return text;
            }
        }
    }
}

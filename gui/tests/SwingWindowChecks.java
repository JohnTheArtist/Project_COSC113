import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.text.JTextComponent;

// Verifies event handlers and captures the rendered native Swing layout.
public final class SwingWindowChecks {
    private static final Path CLUBS = Path.of("clubs.txt");
    private static final String SAVED = "Swing — Société étudiante 東京";
    private static int passed;

    public static void main(String[] args) throws Exception {
        JFrame first = openWorkspace(args);
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = first;
            try {
                String original = Files.readString(CLUBS);
                int initialCount = original.lines().toList().size();
                require(text(frame).contains("SIGN IN.") && findButton(frame, "Rename") == null, "starts signed out");
                checkExplanation(frame);
                button(frame, "Sign in").doClick();
                require(text(frame).contains("Invalid username or password."), "sign-in error");
                terminal(frame, "not-a-user");
                terminal(frame, "Admin113!");
                require(label(frame, "SIGN IN.") && findButton(frame, "List clubs") == null,
                        "unknown account rejected");
                terminal(frame, "AdMiN");
                terminal(frame, "admin113!");
                require(label(frame, "SIGN IN.") && findButton(frame, "Sign out") == null,
                        "password is case-sensitive");
                restrictedUsers(frame);
                require(Files.readString(CLUBS).equals(original), "login and restricted actions leave TXT unchanged");
                button(frame, "Fill sample admin").doClick();
                button(frame, "Sign in").doClick();
                require(text(frame).contains("Signed in as admin (ADMIN)."), "sample admin form opens administrator session");
                button(frame, "List clubs").doClick();
                require(text(frame).contains("C001") && text(frame).contains(initialCount + " clubs loaded."), "full club list");
                require(text(frame).contains("getAdminClubs()"), "club listing shows the actual array method");
                terminal(frame, "99");
                require(text(frame).contains("Enter 1 to list clubs"), "unknown command gives help");
                terminal(frame, "4");
                terminal(frame, "not-a-club");
                require(text(frame).contains("Club not found."), "unknown ID rejected");
                terminal(frame, "0");
                require(label(frame, "Command"), "cancel returns the terminal to command mode");
                terminal(frame, "4");
                terminal(frame, " c001 ");
                terminal(frame, "  ");
                require(text(frame).contains("Name cannot be empty or contain |."), "blank name rejected");
                terminal(frame, "Bad|Name");
                require(Files.readString(CLUBS).equals(original), "separator validation leaves TXT unchanged");
                terminal(frame, "Swing Terminal Verified");
                require(text(frame).contains("Swing Terminal Verified"), "terminal updates the application");
                String beforeDialog = Files.readString(CLUBS);
                renameInDialog(frame, "Cancelled attempt", false);
                require(Files.readString(CLUBS).equals(beforeDialog) && label(frame, "Swing Terminal Verified"),
                        "dialog cancellation leaves memory and TXT unchanged");
                renameInDialog(frame, "  " + SAVED + "  ", true);
                require(label(frame, SAVED), "graphical rename saves accented and non-Latin text");
                button(frame, "clubs.txt").doClick();
                require(text(frame).contains("C001|" + SAVED), "live text-file preview");
                var expected = original.lines().map(line -> line.startsWith("C001|") ? "C001|" + SAVED : line).toList();
                require(Files.readAllLines(CLUBS).equals(expected), "TXT changes only the chosen row and trims the name");
                button(frame, "ClubFile.java").doClick();
                require(text(frame).contains("writer.write"), "real file writer source can be selected");
                require(text(frame).contains("ClubFile turns objects into TXT records")
                                && text(frame).contains("Lab 6 File I/O")
                                && text(frame).contains("FileIO_Exercise"),
                        "saving shows file-specific explanations and verified lesson references");
                frame.validate();
                JButton finalFile = button(frame, "AccessControl.java");
                Container fileBar = finalFile.getParent();
                require(new Rectangle(0, 0, fileBar.getWidth(), fileBar.getHeight()).contains(finalFile.getBounds()),
                        "last file tab is fully visible even with six related files");
                fileUnavailable(frame);
                button(frame, "Pause reflection").doClick();
                require(findButton(frame, "Resume reflection") != null, "pause switches to resume");
                button(frame, "Resume reflection").doClick();
                require(findButton(frame, "Pause reflection") != null, "resume restores pause control");
                if (args.length == 1) {
                    snapshot(frame, new File(args[0]));
                }
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            } finally {
                frame.dispose();
            }
        });
        JFrame reopened = openWorkspace(new String[0]);
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = reopened;
            try {
                button(frame, "Fill sample admin").doClick();
                button(frame, "Sign in").doClick();
                button(frame, "List clubs").doClick();
                require(label(frame, SAVED), "new Swing window reloads the Unicode name");
            } finally {
                frame.dispose();
            }
        });
        checkStartupFailure();
        System.out.println(passed + " Swing window checks passed.");
    }

    private static JFrame openWorkspace(String[] args) throws Exception {
        CountDownLatch ready = new CountDownLatch(1);
        JFrame[] opened = new JFrame[1];
        Container[] page = new Container[1];
        boolean[] fadedOverForm = {false};
        Timer poll = new Timer(40, null);
        BowieSwing.main(new String[0]);
        try {
            SwingUtilities.invokeAndWait(() -> {
                JFrame frame = opened[0] = frame();
                page[0] = frame.getContentPane();
                Component splash = named(frame, "bowie-startup");
                require(splash != null && splash.isShowing()
                                && splash.getParent() == named(frame, "application-body")
                                && splash.getBackground().equals(Color.decode(DemoLook.GOLD)),
                        "yellow startup appears only in the center application panel");
                Component terminalInput = named(frame, "terminal-input");
                require(terminalInput.isShowing() && !terminalInput.isEnabled()
                                && named(frame, "explanation-scroll").isShowing(),
                        "terminal and source stay visible while the center loads");
                List<Component> components = nodes(splash);
                require(components.stream().anyMatch(node -> node instanceof JLabel logo
                                && "startup-logo".equals(logo.getName()) && logo.getIcon() != null)
                                && components.stream().anyMatch(node -> node instanceof JProgressBar progress
                                && "startup-progress".equals(progress.getName()) && progress.isIndeterminate())
                                && findButton(frame, "Sign in") == null,
                        "startup shows official logo and loading indicator");
                poll.addActionListener(event -> {
                    boolean formReady = findButton(frame, "Sign in") != null;
                    Component cover = named(frame, "bowie-startup");
                    if (formReady && cover != null && cover.isShowing() && !terminalInput.isEnabled()
                            && cover.getSize().equals(cover.getParent().getSize())) {
                        fadedOverForm[0] = true;
                    }
                    if (formReady && terminalInput.isEnabled()) {
                        poll.stop();
                        ready.countDown();
                    }
                });
                poll.start();
                if (args.length == 1) {
                    try { snapshot(frame, Path.of(args[0]).resolveSibling("bowie-swing-startup.png").toFile()); }
                    catch (Exception exception) { throw new IllegalStateException(exception); }
                }
            });
            if (!ready.await(8, TimeUnit.SECONDS)) { throw new AssertionError("Swing startup did not reach sign-in"); }
            SwingUtilities.invokeAndWait(() -> {
                require(fadedOverForm[0], "the fading splash is drawn over the sign-in form");
                require(opened[0].isShowing() && opened[0].getContentPane() == page[0]
                                && named(opened[0], "bowie-startup") == null
                                && findButton(named(opened[0], "application-body"), "Sign in") != null,
                        "sign-in replaces the splash inside the same workspace");
            });
            return opened[0];
        } catch (Exception | AssertionError exception) {
            SwingUtilities.invokeAndWait(() -> {
                poll.stop();
                if (opened[0] != null) { opened[0].dispose(); }
            });
            throw exception;
        }
    }

    private static void checkStartupFailure() throws Exception {
        Path backup = Files.move(CLUBS, Path.of("clubs.startup-backup"));
        JFrame[] opened = new JFrame[1];
        CountDownLatch dismissed = new CountDownLatch(1);
        boolean[] showedError = {false};
        Timer poll = new Timer(50, null);
        try {
            BowieSwing.main(new String[0]);
            SwingUtilities.invokeAndWait(() -> {
                JFrame frame = opened[0] = frame();
                poll.addActionListener(event -> {
                    for (Window window : frame.getOwnedWindows()) {
                        if (window instanceof JDialog dialog && dialog.isShowing()) {
                            showedError[0] = "Could not start BowieConnect".equals(dialog.getTitle())
                                    && text(dialog).contains("TXT files") && findButton(frame, "Sign in") == null;
                            dialog.dispose();
                            poll.stop();
                            SwingUtilities.invokeLater(dismissed::countDown);
                        }
                    }
                });
                poll.start();
            });
            require(dismissed.await(8, TimeUnit.SECONDS) && showedError[0],
                    "startup explains missing TXT data before sign-in");
            SwingUtilities.invokeAndWait(() -> require(!opened[0].isDisplayable(), "startup error closes the window"));
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                poll.stop();
                if (opened[0] != null) { opened[0].dispose(); }
            });
            Files.move(backup, CLUBS);
        }
    }

    private static void snapshot(JFrame frame, File path) throws Exception {
        frame.validate();
        BufferedImage image = new BufferedImage(frame.getContentPane().getWidth(),
                frame.getContentPane().getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        frame.getContentPane().printAll(graphics);
        graphics.dispose();
        ImageIO.write(image, "png", path);
    }

    private static void terminal(JFrame frame, String input) {
        for (Component node : nodes(frame)) {
            if (node instanceof JTextField field && field.isShowing()
                    && ("terminal-input".equals(node.getName()) || "terminal-password".equals(node.getName()))) {
                field.setText(input);
                field.postActionEvent();
                return;
            }
        }
        throw new AssertionError("Terminal input unavailable");
    }

    private static void renameInDialog(JFrame frame, String value, boolean save) {
        boolean[] handled = {false};
        SwingUtilities.invokeLater(() -> {
            for (Window window : frame.getOwnedWindows()) {
                if (!window.isShowing()) { continue; }
                for (Component node : nodes(window)) {
                    if (node instanceof JTextField input && "club-name".equals(input.getName())) {
                        input.setText(value);
                        String key = save ? "OptionPane.okButtonText" : "OptionPane.cancelButtonText";
                        JButton action = findButton(window, UIManager.getString(key));
                        if (action != null) { handled[0] = true; action.doClick(); }
                        else { window.dispose(); }
                        return;
                    }
                }
                window.dispose();
            }
        });
        button(frame, "Rename").doClick();
        if (!handled[0]) { throw new AssertionError("Swing rename dialog action unavailable"); }
    }

    private static void restrictedUsers(JFrame frame) {
        String[][] accounts = {{"member", "Member113!"}, {"officer", "Officer113!"}, {"mentor", "Mentor113!"}};
        for (String[] account : accounts) {
            terminal(frame, account[0]);
            require(nodes(frame).stream().anyMatch(node -> node instanceof JPasswordField && node.isShowing()
                    && "terminal-password".equals(node.getName())), account[0] + " gets a secure password field");
            terminal(frame, account[1]);
            require(text(frame).contains("Signed in as " + account[0]) && findButton(frame, "List clubs") == null,
                    account[0] + " signs in without admin controls");
            require(text(frame).contains("Password: ••••••••") && !text(frame).contains(account[1]),
                    account[0] + " password is not echoed");
            for (String command : new String[]{"1", "4"}) {
                terminal(frame, command);
                require(text(frame).contains("Access denied. Administrator required."), account[0] + " cannot use " + command);
            }
            terminal(frame, "0");
            require(label(frame, "SIGN IN.") && findButton(frame, "Sign out") == null, account[0] + " session clears");
        }
    }

    private static void checkExplanation(JFrame frame) {
        button(frame, "AccountManagement.java").doClick();
        frame.validate();
        JScrollPane guide = (JScrollPane) nodes(frame).stream()
                .filter(node -> "explanation-scroll".equals(node.getName()))
                .findFirst().orElseThrow();
        JTextPane explanation = (JTextPane) guide.getViewport().getView();
        String notes = explanation.getText();
        require(notes.contains("What this class does") && notes.contains("Why it is involved in this action")
                        && notes.contains("Java concepts and COSC 113") && notes.contains("What to remember")
                        && notes.contains("Lab 8, Main.java") && notes.contains("Lines "),
                "login guide includes class role, line ranges, course and takeaway");
        JScrollBar scroll = guide.getVerticalScrollBar();
        require(scroll.getVisibleAmount() > 0 && scroll.getMaximum() > scroll.getVisibleAmount(),
                "explanation has more content than its visible viewport");
        scroll.setValue(scroll.getMaximum());
        require(scroll.getValue() + scroll.getVisibleAmount() == scroll.getMaximum(),
                "reader can reach the end of the explanation");
        button(frame, "AccessControl.java").doClick();
        require(explanation.getCaretPosition() == 0 && explanation.getText().contains("AccessControl answers permission questions"),
                "switching class changes the guide and returns it to the top");
        button(frame, "DemoSession.java").doClick();
        require(text(frame).contains("void signIn(") && explanation.getText().contains("DemoSession connects input to the screen"),
                "shared controller excerpt and explanation are both available");
    }

    private static void fileUnavailable(JFrame frame) throws Exception {
        Path backup = Path.of("clubs-window-check.backup");
        byte[] saved = Files.readAllBytes(CLUBS);
        Files.move(CLUBS, backup);
        try {
            Files.createDirectory(CLUBS);
            terminal(frame, "4");
            terminal(frame, "C001");
            terminal(frame, "This change must not survive");
            require(text(frame).contains("The club name was not changed."), "file write error is visible in the window");
            require(label(frame, SAVED) && !label(frame, "This change must not survive"),
                    "failed write restores the previous name in the directory");
        } finally {
            if (Files.isDirectory(CLUBS)) { Files.delete(CLUBS); }
            Files.move(backup, CLUBS);
        }
        require(java.util.Arrays.equals(Files.readAllBytes(CLUBS), saved), "previous TXT is intact for this failure mode");
        button(frame, "List clubs").doClick();
    }

    private static boolean label(JFrame frame, String value) {
        return nodes(frame).stream().anyMatch(node -> node instanceof JLabel label && value.equals(label.getText()));
    }

    private static JFrame frame() {
        for (Frame frame : Frame.getFrames()) {
            if (frame instanceof JFrame window && window.isShowing() && window.getTitle().endsWith("Swing")) { return window; }
        }
        throw new AssertionError("Swing window unavailable");
    }

    private static Component named(Component parent, String name) {
        return nodes(parent).stream().filter(node -> name.equals(node.getName())).findFirst().orElse(null);
    }

    private static JButton button(Component parent, String label) {
        JButton found = findButton(parent, label);
        if (found != null) { return found; }
        throw new AssertionError("Missing button: " + label);
    }

    private static JButton findButton(Component parent, String label) {
        for (Component node : nodes(parent)) {
            if (node instanceof JButton button && label.equals(button.getText())) { return button; }
        }
        return null;
    }

    private static String text(Component parent) {
        StringBuilder text = new StringBuilder();
        for (Component node : nodes(parent)) {
            if (node instanceof JLabel label) { text.append(label.getText()).append('\n'); }
            if (node instanceof JTextComponent field && !(field instanceof JPasswordField)) {
                text.append(field.getText()).append('\n');
            }
        }
        return text.toString();
    }

    private static List<Component> nodes(Component node) {
        List<Component> result = new ArrayList<>();
        result.add(node);
        if (node instanceof Container parent) {
            for (Component child : parent.getComponents()) { result.addAll(nodes(child)); }
        }
        return result;
    }

    private static void require(boolean condition, String name) {
        if (!condition) { throw new AssertionError(name); }
        passed++;
        System.out.println("PASS " + name);
    }
}

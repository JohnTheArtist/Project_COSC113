import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

// Checks the JavaFX controls and a fresh window using the saved TXT data.
public final class FxWindowChecks extends Application {
    private static Throwable failure;
    private static int passed;
    private static final Path CLUBS = Path.of("clubs.txt");
    private static final String SAVED = "JavaFX — Société étudiante 東京";
    private BowieFx application;
    private Stage activeStage;

    public static void main(String[] args) {
        launch(args);
        if (failure != null) { throw new AssertionError("JavaFX window check failed", failure); }
        System.out.println(passed + " JavaFX window checks passed.");
    }

    @Override
    public void start(Stage stage) {
        Platform.setImplicitExit(false);
        try {
            openWorkspace(stage, () -> checkFirstWindow(stage));
            if (getParameters().getRaw().size() == 1) {
                Path capture = Path.of(getParameters().getRaw().getFirst());
                snapshot(stage.getScene(), capture.resolveSibling("bowie-javafx-startup.png").toString());
            }
        } catch (Throwable exception) {
            finish(exception);
        }
    }

    private void openWorkspace(Stage stage, Runnable check) {
        activeStage = stage;
        application = new BowieFx();
        application.start(stage);
        Scene scene = stage.getScene();
        scene.getRoot().applyCss();
        Node appBody = scene.lookup("#application-body");
        Node terminalInput = scene.lookup("#terminal-input");
        Node source = scene.lookup("#source-scroll");
        require(stage.isShowing() && scene.lookup("#bowie-startup") instanceof Region splash
                        && splash.getParent() == appBody
                        && splash.getBackground().getFills().getFirst().getFill().equals(Color.web(DemoLook.GOLD)),
                "yellow startup appears only in the center application panel");
        require(terminalInput.isVisible() && terminalInput.isDisabled() && source.isVisible(),
                "terminal and source stay visible while the center loads");
        require(scene.lookup("#startup-logo") instanceof ImageView logo && !logo.getImage().isError()
                        && scene.lookup("#startup-progress") instanceof ProgressBar progress && progress.isIndeterminate()
                        && findButton(scene, "Sign in") == null, "startup shows official logo and loading indicator");
        PauseTransition timeout = new PauseTransition(Duration.seconds(8));
        timeout.setOnFinished(event -> finish(new AssertionError("JavaFX startup did not reach sign-in")));
        var page = scene.getRoot();
        Node splash = scene.lookup("#bowie-startup");
        boolean[] fadedOverForm = {false};
        splash.opacityProperty().addListener((property, previous, current) -> {
            if (current.doubleValue() > 0 && current.doubleValue() < 1) {
                fadedOverForm[0] = appBody.lookup("#sign-in") != null && terminalInput.isDisabled();
            }
        });
        splash.sceneProperty().addListener((property, previous, current) -> Platform.runLater(() -> {
            timeout.stop();
            try {
                require(fadedOverForm[0], "the fading splash is drawn over the sign-in form");
                require(stage.isShowing() && scene.getRoot() == page && appBody.lookup("#sign-in") != null
                                && scene.lookup("#bowie-startup") == null && !terminalInput.isDisabled(),
                        "sign-in replaces the splash inside the same workspace");
                check.run();
            } catch (Throwable exception) {
                finish(exception);
            }
        }));
        timeout.play();
    }

    private void checkFirstWindow(Stage stage) {
        try {
            Scene scene = stage.getScene();
            String original = Files.readString(CLUBS);
            int initialCount = original.lines().toList().size();
            require(text(scene).contains("SIGN IN.") && findButton(scene, "Rename") == null, "starts signed out");
            checkExplanation(scene);
            button(scene, "Sign in").fire();
            require(text(scene).contains("Invalid username or password."), "sign-in error");
            formLogin(scene, "not-a-user", "Admin113!");
            require(text(scene).contains("Invalid username or password."), "unknown account rejected");
            formLogin(scene, "AdMiN", "admin113!");
            require(text(scene).contains("Invalid username or password."), "password is case-sensitive");
            restrictedUsers(scene);
            require(Files.readString(CLUBS).equals(original), "login and restricted actions leave TXT unchanged");
            button(scene, "Fill sample admin").fire();
            button(scene, "Sign in").fire();
            require(text(scene).contains("ADMIN"), "sample admin form opens administrator session");
            button(scene, "List clubs").fire();
            require(text(scene).contains("C001") && text(scene).contains(initialCount + " clubs loaded."), "full club list");
            require(text(scene).contains("getAdminClubs()"), "club listing shows the actual array method");
            terminal(scene, "99");
            require(text(scene).contains("Enter 1 to list clubs"), "unknown command gives help");
            terminal(scene, "4");
            terminal(scene, "not-a-club");
            require(text(scene).contains("Club not found."), "unknown ID rejected");
            terminal(scene, "0");
            require(((TextField) scene.lookup("#terminal-input")).getAccessibleText().equals("Command"),
                    "cancel returns the terminal to command mode");
            terminal(scene, "4");
            terminal(scene, " c001 ");
            terminal(scene, "Bad|Name");
            require(text(scene).contains("Name cannot be empty or contain |."), "rename validation");
            terminal(scene, "JavaFX Terminal Verified");
            require(text(scene).contains("JavaFX Terminal Verified"), "terminal updates the application");
            String beforeDialog = Files.readString(CLUBS);
            withRenameDialog(scene, stage, modal -> {
                renameField(modal).setText("Cancelled attempt");
                button(modal, "Cancel").fire();
            });
            require(Files.readString(CLUBS).equals(beforeDialog) && text(scene).contains("JavaFX Terminal Verified"),
                    "dialog cancellation leaves memory and TXT unchanged");
            withRenameDialog(scene, stage, modal -> {
                renameField(modal).setText("   ");
                button(modal, "Save").fire();
                require(text(modal).contains("Name cannot be empty or contain |."), "dialog rejects a blank name");
                renameField(modal).setText("  " + SAVED + "  ");
                button(modal, "Save").fire();
            });
            require(text(scene).contains(SAVED), "graphical rename saves accented and non-Latin text");
            button(scene, "clubs.txt").fire();
            require(text(scene).contains("C001|" + SAVED), "live text-file preview");
            var expected = original.lines().map(line -> line.startsWith("C001|") ? "C001|" + SAVED : line).toList();
            require(Files.readAllLines(CLUBS).equals(expected), "TXT changes only the chosen row and trims the name");
            button(scene, "ClubFile.java").fire();
            require(text(scene).contains("writer.write"), "real file writer source can be selected");
            require(text(scene).contains("ClubFile turns objects into TXT records")
                            && text(scene).contains("Lab 6 File I/O")
                            && text(scene).contains("FileIO_Exercise"),
                    "saving shows file-specific explanations and verified lesson references");
            fileUnavailable(scene);
            button(scene, "Pause reflection").fire();
            require(findButton(scene, "Resume reflection") != null, "pause switches to resume");
            button(scene, "Resume reflection").fire();
            require(findButton(scene, "Pause reflection") != null, "resume restores pause control");
            if (getParameters().getRaw().size() == 1) { snapshot(scene, getParameters().getRaw().getFirst()); }
            stage.close();
            application.stop();
            Stage reopened = new Stage();
            openWorkspace(reopened, () -> checkRestart(reopened, initialCount));
        } catch (Throwable exception) {
            finish(exception);
        }
    }

    private void checkRestart(Stage reopened, int initialCount) {
        try {
            Scene restarted = reopened.getScene();
            button(restarted, "Fill sample admin").fire();
            button(restarted, "Sign in").fire();
            button(restarted, "List clubs").fire();
            require(text(restarted).contains(SAVED) && text(restarted).contains(initialCount + " clubs loaded."),
                    "new JavaFX window reloads the Unicode name and every club");
            reopened.close();
            application.stop();
            checkStartupFailure();
        } catch (Throwable exception) {
            finish(exception);
        }
    }

    private void checkStartupFailure() throws Exception {
        Path backup = Files.move(CLUBS, Path.of("clubs.startup-backup"));
        activeStage = new Stage();
        application = new BowieFx();
        Timeline poll = new Timeline();
        int[] attempts = {0};
        poll.getKeyFrames().add(new KeyFrame(Duration.millis(50), event -> {
            DialogPane dialog = Window.getWindows().stream()
                    .filter(window -> window.isShowing() && window.getScene().getRoot() instanceof DialogPane)
                    .map(window -> (DialogPane) window.getScene().getRoot()).findFirst().orElse(null);
            if (dialog == null && ++attempts[0] < 160) { return; }
            poll.stop();
            Throwable error = null;
            try {
                require(dialog != null && "Could not start BowieConnect".equals(dialog.getHeaderText())
                        && dialog.getContentText().contains("TXT files")
                        && findButton(activeStage.getScene(), "Sign in") == null,
                        "startup explains missing TXT data before sign-in");
                ((Button) dialog.lookupButton(ButtonType.CLOSE)).fire();
                require(!activeStage.isShowing(), "startup error closes the window");
            } catch (Throwable exception) {
                error = exception;
                if (dialog != null) { dialog.getScene().getWindow().hide(); }
            }
            restoreFixture(backup, error);
        }));
        poll.setCycleCount(Timeline.INDEFINITE);
        try {
            application.start(activeStage);
            poll.play();
        } catch (Throwable exception) {
            restoreFixture(backup, exception);
        }
    }

    private void restoreFixture(Path backup, Throwable exception) {
        try { Files.move(backup, CLUBS); }
        catch (Exception restoreError) {
            if (exception == null) { exception = restoreError; }
            else { exception.addSuppressed(restoreError); }
        }
        finish(exception);
    }

    private void finish(Throwable exception) {
        failure = exception;
        if (activeStage != null) { activeStage.close(); }
        try { if (application != null) { application.stop(); } }
        catch (Exception stopError) {
            if (failure == null) { failure = stopError; }
            else { failure.addSuppressed(stopError); }
        }
        Platform.exit();
    }

    private static void terminal(Scene scene, String input) {
        TextField password = (TextField) scene.lookup("#terminal-password");
        TextField field = password.isVisible() ? password : (TextField) scene.lookup("#terminal-input");
        field.setText(input);
        field.fireEvent(new ActionEvent());
    }

    private static void withRenameDialog(Scene scene, Stage owner, Consumer<Scene> action) {
        Throwable[] error = new Throwable[1];
        Platform.runLater(() -> {
            for (javafx.stage.Window window : javafx.stage.Window.getWindows()) {
                if (window != owner && window.isShowing() && window.getScene() != null) {
                    Scene modal = window.getScene();
                    if (modal.lookup("#club-name") instanceof TextField) {
                        try { action.accept(modal); }
                        catch (Throwable exception) { error[0] = exception; }
                        finally { if (window.isShowing()) { window.hide(); } }
                        return;
                    }
                }
            }
            error[0] = new AssertionError("JavaFX rename dialog unavailable");
            owner.hide();
        });
        button(scene, "Rename").fire();
        if (error[0] != null) { throw new AssertionError("JavaFX dialog check failed", error[0]); }
    }

    private static TextField renameField(Scene scene) { return (TextField) scene.lookup("#club-name"); }

    private static void formLogin(Scene scene, String name, String password) {
        ((TextField) scene.lookup("#username")).setText(name);
        ((PasswordField) scene.lookup("#password")).setText(password);
        button(scene, "Sign in").fire();
    }

    private static void checkExplanation(Scene scene) {
        button(scene, "AccountManagement.java").fire();
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        ScrollPane guide = (ScrollPane) scene.lookup("#explanation-scroll");
        String notes = text(scene);
        require(notes.contains("What this class does") && notes.contains("Why it is involved in this action")
                        && notes.contains("Java concepts and COSC 113") && notes.contains("What to remember")
                        && notes.contains("Lab 8, Main.java") && notes.contains("Lines "),
                "login guide includes class role, line ranges, course and takeaway");
        require(guide.getViewportBounds().getHeight() > 0
                        && guide.getContent().getLayoutBounds().getHeight() > guide.getViewportBounds().getHeight(),
                "explanation has more content than its visible viewport");
        guide.setVvalue(guide.getVmax());
        require(guide.getVvalue() == guide.getVmax(), "reader can reach the end of the explanation");
        button(scene, "AccessControl.java").fire();
        require(guide.getVvalue() == 0 && text(scene).contains("AccessControl answers permission questions"),
                "switching class changes the guide and returns it to the top");
        button(scene, "DemoSession.java").fire();
        require(text(scene).contains("void signIn(") && text(scene).contains("DemoSession connects input to the screen"),
                "shared controller excerpt and explanation are both available");
    }

    private static void restrictedUsers(Scene scene) {
        String[][] accounts = {{"member", "Member113!"}, {"officer", "Officer113!"}, {"mentor", "Mentor113!"}};
        for (String[] account : accounts) {
            terminal(scene, account[0]);
            require(scene.lookup("#terminal-password").isVisible(), account[0] + " gets a secure password field");
            terminal(scene, account[1]);
            require(text(scene).contains("Signed in as " + account[0]) && findButton(scene, "List clubs") == null,
                    account[0] + " signs in without admin controls");
            String log = ((TextArea) scene.lookup(".terminal-output")).getText();
            require(log.contains("Password: ••••••••") && !log.contains(account[1]), account[0] + " password is not echoed");
            for (String command : new String[]{"1", "4"}) {
                terminal(scene, command);
                require(text(scene).contains("Access denied. Administrator required."), account[0] + " cannot use " + command);
            }
            terminal(scene, "0");
            require(text(scene).contains("SIGN IN.") && findButton(scene, "Sign out") == null, account[0] + " session clears");
        }
    }

    private static void fileUnavailable(Scene scene) throws Exception {
        Path backup = Path.of("clubs-window-check.backup");
        byte[] saved = Files.readAllBytes(CLUBS);
        Files.move(CLUBS, backup);
        try {
            Files.createDirectory(CLUBS);
            terminal(scene, "4");
            terminal(scene, "C001");
            terminal(scene, "This change must not survive");
            require(text(scene).contains("The club name was not changed."), "file write error is visible in the window");
            require(text(scene).contains(SAVED) && !text(scene).contains("This change must not survive"),
                    "failed write restores the previous name in the directory");
        } finally {
            if (Files.isDirectory(CLUBS)) { Files.delete(CLUBS); }
            Files.move(backup, CLUBS);
        }
        require(java.util.Arrays.equals(Files.readAllBytes(CLUBS), saved), "previous TXT is intact for this failure mode");
        button(scene, "List clubs").fire();
    }

    private static Button button(Scene scene, String name) {
        Button found = findButton(scene, name);
        if (found != null) { return found; }
        throw new AssertionError("Missing button: " + name);
    }

    private static Button findButton(Scene scene, String name) {
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        for (Node node : scene.getRoot().lookupAll(".button")) {
            if (node instanceof Button button && button.getText().equals(name)) { return button; }
        }
        return null;
    }

    private static String text(Scene scene) {
        StringBuilder text = new StringBuilder();
        for (Node node : scene.getRoot().lookupAll(".label")) {
            if (node instanceof Label label) { text.append(label.getText()).append('\n'); }
        }
        return text.toString();
    }

    private static void snapshot(Scene scene, String path) throws Exception {
        WritableImage snapshot = scene.snapshot(null);
        int width = (int) snapshot.getWidth();
        int height = (int) snapshot.getHeight();
        int[] pixels = new int[width * height];
        snapshot.getPixelReader().getPixels(0, 0, width, height,
                javafx.scene.image.PixelFormat.getIntArgbInstance(), pixels, 0, width);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, width, height, pixels, 0, width);
        ImageIO.write(image, "png", Path.of(path).toFile());
    }

    private static void require(boolean condition, String name) {
        if (!condition) { throw new AssertionError(name); }
        passed++;
        System.out.println("PASS " + name);
    }
}

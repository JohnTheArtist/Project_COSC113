import java.io.IOException;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import javafx.util.Duration;

// Native JavaFX window for the same live demonstration as the Swing version.
public final class BowieFx extends Application {
    private DemoSession session;
    private DemoLock lock;
    private Stage stage;
    private Task<DemoSession> startupLoad;
    private PauseTransition startupDelay;
    private FadeTransition startupFade;
    private boolean splashReady;
    private Font display;
    private final DoubleProperty phase = new SimpleDoubleProperty();
    private Timeline animation;
    private final TextArea terminal = new TextArea();
    private final TextField command = new TextField();
    private final PasswordField commandPassword = new PasswordField();
    private final Label prompt = new Label();
    private final Button send = button("Enter", true);
    private final TextField username = new TextField();
    private final PasswordField password = new PasswordField();
    private final VBox appContent = new VBox(10);
    private final StackPane appBody = new StackPane();
    private final Label role = new Label();
    private final Label appTitle = new Label("SIGN IN.");
    private final Label status = new Label();
    private final FlowPane files = new FlowPane(5, 5);
    private final VBox code = new VBox(1);
    private final ScrollPane sourceScroll = scroll(code);
    private final VBox notes = new VBox(9);
    private final ScrollPane notesScroll = scroll(notes);
    private DemoTrace renderedTrace;

    public static void main(String[] args) { launch(args); }

    @Override
    public void start(Stage window) {
        stage = window;
        display = Font.loadFont(DemoLook.asset("BarlowCondensed-Black.ttf").toUri().toString(), 100);
        Font.loadFont(DemoLook.asset("SpaceMono-Regular.ttf").toUri().toString(), 13);
        if (display == null) { display = Font.font("SansSerif", 100); }
        GridPane panels = workspace();
        VBox page = new VBox(13, masthead(), panels);
        page.setPadding(new Insets(8, 20, 20, 20));
        VBox.setVgrow(panels, Priority.ALWAYS);
        Scene scene = new Scene(page, 1350, 850);
        scene.getStylesheets().add(DemoLook.asset("bowie-fx.css").toUri().toString());
        stage.setTitle("BowieConnect — JavaFX");
        stage.setMinWidth(990);
        stage.setMinHeight(660);
        stage.setScene(scene);
        stage.show();
        animation.play();
        try {
            lock = new DemoLock();
        } catch (IOException exception) {
            failStartup(exception);
            return;
        }
        // Let the logo render while the TXT readers prepare the first session.
        startupDelay = new PauseTransition(Duration.millis(DemoLook.STARTUP_MIN_MILLIS));
        startupDelay.setOnFinished(event -> {
            splashReady = true;
            showSignInWhenReady();
        });
        startupLoad = new Task<>() {
            @Override protected DemoSession call() { return new DemoSession(); }
        };
        startupLoad.setOnSucceeded(event -> {
            session = startupLoad.getValue();
            showSignInWhenReady();
        });
        startupLoad.setOnFailed(event -> failStartup(startupLoad.getException()));
        Thread loader = new Thread(startupLoad, "BowieConnect startup");
        loader.setDaemon(true);
        startupDelay.play();
        loader.start();
    }

    private StackPane startupScreen() {
        Image official = new Image(DemoLook.asset(DemoLook.STARTUP_LOGO).toUri().toString());
        ImageView logo = new ImageView(official);
        logo.setId("startup-logo");
        logo.setAccessibleText("Bowie State University");
        logo.setFitWidth(DemoLook.STARTUP_LOGO_WIDTH);
        logo.setPreserveRatio(true);
        ProgressBar progress = new ProgressBar(ProgressIndicator.INDETERMINATE_PROGRESS);
        progress.setId("startup-progress");
        progress.setAccessibleText(DemoLook.STARTUP_MESSAGE);
        progress.setPrefSize(102, 4);
        progress.setMaxWidth(102);
        Label caption = new Label(DemoLook.STARTUP_MESSAGE);
        VBox loading = new VBox(9, progress, caption);
        loading.setAlignment(Pos.CENTER);
        VBox center = new VBox(30, official.isError() ? new Label("Bowie State University") : logo, loading);
        center.setAlignment(Pos.CENTER);
        StackPane splash = new StackPane(center);
        splash.setId("bowie-startup");
        splash.getStyleClass().add("startup");
        return splash;
    }

    private void showSignInWhenReady() {
        if (!splashReady || session == null || !stage.isShowing()) { return; }
        Node splash = appBody.getChildren().getFirst();
        VBox signIn = applicationView();
        rebuildApp();
        // Reveal the form underneath the fading splash, keeping the panel filled throughout.
        appBody.getChildren().addFirst(signIn);
        startupFade = new FadeTransition(Duration.millis(DemoLook.STARTUP_FADE_MILLIS), splash);
        startupFade.setInterpolator(Interpolator.EASE_BOTH);
        startupFade.setFromValue(1);
        startupFade.setToValue(0);
        startupFade.setOnFinished(event -> {
            refresh();
            command.setDisable(false);
            send.setDisable(false);
            appBody.getChildren().remove(splash);
            username.requestFocus();
        });
        startupFade.play();
    }

    private void failStartup(Throwable failure) {
        if (startupDelay != null) { startupDelay.stop(); }
        if (!stage.isShowing()) { return; }
        Alert alert = new Alert(Alert.AlertType.ERROR, failure.getMessage(), ButtonType.CLOSE);
        alert.initOwner(stage);
        alert.setTitle("BowieConnect");
        alert.setHeaderText("Could not start BowieConnect");
        alert.setOnHidden(event -> stage.close());
        alert.show();
    }

    @Override
    public void stop() throws IOException {
        if (startupDelay != null) { startupDelay.stop(); }
        if (startupLoad != null) { startupLoad.cancel(); }
        if (startupFade != null) { startupFade.stop(); }
        if (animation != null) { animation.stop(); }
        if (lock != null) {
            lock.close();
            lock = null;
        }
    }

    private VBox masthead() {
        Label marker = mono("COSC 113  /  JAVAFX");
        Button pause = button("Pause reflection", false);
        pause.setId("pause-reflection");
        HBox controls = rail(marker, pause);
        controls.getStyleClass().add("mast-rail");

        Text first = new Text("BOWIE ");
        first.setFill(Color.web(DemoLook.IVORY));
        Text second = new Text("CONNECT");
        String fontFamily = "-fx-font-family: '" + display.getFamily() + "'; -fx-font-size: ";
        first.setStyle(fontFamily + "104px;");
        second.setStyle(fontFamily + "104px;");
        TextFlow wordmark = new TextFlow(first, second);
        StackPane hero = new StackPane(wordmark);
        hero.setMinHeight(112);
        hero.setPrefHeight(135);
        hero.setMaxHeight(145);
        hero.setAlignment(Pos.CENTER_LEFT);

        hero.widthProperty().addListener((property, previous, width) -> {
            String style = fontFamily + Math.min(118, Math.max(72, width.doubleValue() / 10)) + "px;";
            first.setStyle(style);
            second.setStyle(style);
        });
        phase.addListener((property, oldPhase, newPhase) -> {
            double shift = newPhase.doubleValue();
            double glow = DemoLook.reflection(shift);
            hero.setBackground(new Background(new BackgroundFill(new RadialGradient(
                    0, 0, shift, .55, .65, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.color(.79, .66, .89, .44 * glow)),
                    new Stop(.65, Color.color(.87, .66, .32, .22 * glow)),
                    new Stop(1, Color.BLACK)), CornerRadii.EMPTY, Insets.EMPTY)));
            second.setFill(new LinearGradient(shift - .45, 0, shift + .45, 1, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web(DemoLook.GOLD)), new Stop(.35, Color.web("#fff3d4")),
                    new Stop(.55, Color.web(DemoLook.LILAC)), new Stop(.7, Color.web("#c6daf7")),
                    new Stop(1, Color.web(DemoLook.GOLD))));
        });
        phase.set(.01);
        animation = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(phase, 0)),
                new KeyFrame(Duration.seconds(14), new KeyValue(phase, 1)));
        animation.setCycleCount(Timeline.INDEFINITE);
        pause.setOnAction(event -> {
            if (animation.getStatus() == javafx.animation.Animation.Status.RUNNING) {
                animation.pause();
                pause.setText("Resume reflection");
            } else {
                animation.play();
                pause.setText("Pause reflection");
            }
        });
        return new VBox(3, controls, hero, mono("Student Club Management  /  Live TXT demonstration"));
    }

    private GridPane workspace() {
        GridPane grid = new GridPane();
        double[] widths = {25, 40, 35};
        for (double width : widths) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(width);
            column.setFillWidth(true);
            grid.getColumnConstraints().add(column);
        }
        RowConstraints row = new RowConstraints();
        row.setVgrow(Priority.ALWAYS);
        grid.getRowConstraints().add(row);
        grid.addRow(0, terminalPanel(), applicationPanel(), tracePanel());
        return grid;
    }

    private VBox terminalPanel() {
        terminal.setEditable(false);
        terminal.setWrapText(true);
        terminal.getStyleClass().add("terminal-output");
        terminal.setAccessibleText("Terminal output");
        VBox.setVgrow(terminal, Priority.ALWAYS);
        command.setId("terminal-input");
        commandPassword.setId("terminal-password");
        StackPane inputFields = new StackPane(command, commandPassword);
        HBox.setHgrow(inputFields, Priority.ALWAYS);
        command.setDisable(true);
        commandPassword.setVisible(false);
        send.setDisable(true);
        Runnable submit = () -> {
            if (command.isDisabled()) { return; }
            boolean wasSignedIn = session.signedIn();
            session.submit(session.prompt().equals("Password") ? commandPassword.getText() : command.getText());
            command.clear();
            commandPassword.clear();
            if (wasSignedIn != session.signedIn() || session.listed()) { rebuildApp(); }
            else if (session.prompt().equals("Password")) { username.setText(session.pendingUser()); }
            refresh();
            (session.prompt().equals("Password") ? commandPassword : command).requestFocus();
        };
        command.setOnAction(event -> submit.run());
        commandPassword.setOnAction(event -> submit.run());
        send.setOnAction(event -> submit.run());
        prompt.getStyleClass().add("mono");
        VBox input = new VBox(6, prompt, new HBox(5, inputFields, send));
        input.getStyleClass().add("terminal-entry");
        VBox panel = new VBox(0, rail(displayLabel("TERMINAL", 26), mono("JAVA")), terminal, input);
        panel.getStyleClass().addAll("panel", "terminal");
        return panel;
    }

    private VBox applicationPanel() {
        role.getStyleClass().add("role");
        appBody.setId("application-body");
        appBody.getChildren().add(startupScreen());
        VBox.setVgrow(appBody, Priority.ALWAYS);
        VBox panel = new VBox(0, rail(displayLabel("APPLICATION", 26), role), appBody);
        panel.getStyleClass().addAll("panel", "application");
        return panel;
    }

    private VBox applicationView() {
        appTitle.setFont(Font.font(display.getFamily(), 65));
        appTitle.getStyleClass().add("app-title");
        StackPane poster = new StackPane(appTitle);
        poster.setAlignment(Pos.CENTER_LEFT);
        poster.getStyleClass().add("poster");
        appContent.getStyleClass().add("app-content");
        ScrollPane scroll = scroll(appContent);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        status.setWrapText(true);
        status.getStyleClass().add("app-status");
        return new VBox(0, poster, scroll, status);
    }

    private void rebuildApp() {
        appContent.getChildren().clear();
        appTitle.setText(session.signedIn() ? "THE CLUBS." : "SIGN IN.");
        if (!session.signedIn()) {
            username.clear();
            password.clear();
            username.setId("username");
            password.setId("password");
            Button signIn = button("Sign in", true);
            signIn.setId("sign-in");
            Runnable login = () -> {
                session.signIn(username.getText(), password.getText());
                password.clear();
                commandPassword.clear();
                if (session.signedIn()) { rebuildApp(); }
                refresh();
            };
            signIn.setOnAction(event -> login.run());
            password.setOnAction(event -> login.run());
            Button sample = button("Fill sample admin", false);
            sample.setId("sample-admin");
            sample.setOnAction(event -> {
                username.setText("admin");
                password.setText("Admin113!");
                signIn.requestFocus();
            });
            appContent.getChildren().addAll(field("Username", username), field("Password", password),
                    new FlowPane(8, 8, signIn, sample));
        } else {
            Button signOut = button("Sign out", false);
            signOut.setOnAction(event -> { session.signOut(); rebuildApp(); refresh(); });
            if (session.canEdit()) {
                Button list = button("List clubs", true);
                list.setId("list-clubs");
                list.setOnAction(event -> { session.listClubs(); rebuildApp(); refresh(); });
                appContent.getChildren().add(new HBox(8, list, signOut));
                if (session.listed()) {
                    for (Club club : session.entries()) { appContent.getChildren().add(clubRow(club)); }
                }
            } else {
                Label note = new Label("Club management is available to administrators in this walkthrough.");
                note.setWrapText(true);
                appContent.getChildren().addAll(signOut, note);
            }
        }
    }

    private HBox clubRow(Club club) {
        Label name = displayLabel(club.getName(), 27);
        name.setMaxWidth(Double.MAX_VALUE);
        name.setTooltip(new Tooltip(club.getName()));
        HBox.setHgrow(name, Priority.ALWAYS);
        Button rename = button("Rename", false);
        rename.setAccessibleText("Rename " + club.getId());
        rename.setOnAction(event -> editClub(club));
        HBox row = new HBox(8, mono(club.getId()), name, rename);
        row.getStyleClass().add("club-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void editClub(Club club) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(stage);
        dialog.setTitle("Rename " + club.getId());
        dialog.setHeaderText("RENAME CLUB.");
        DialogPane pane = dialog.getDialogPane();
        pane.getStylesheets().add(DemoLook.asset("bowie-fx.css").toUri().toString());
        pane.getStyleClass().add("application");
        pane.setPrefWidth(380);
        ButtonType save = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(save, ButtonType.CANCEL);
        TextField name = new TextField(club.getName());
        name.setId("club-name");
        Label error = new Label();
        error.setWrapText(true);
        error.getStyleClass().add("error");
        pane.setContent(new VBox(8, field("New club name", name), error));
        pane.lookupButton(save).getStyleClass().add("primary");
        pane.lookupButton(save).addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (!session.rename(club.getId(), name.getText())) {
                error.setText(session.status());
                refresh();
                event.consume();
            }
        });
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == save) {
            rebuildApp();
            refresh();
            showExcerpt(2);
        }
    }

    private VBox tracePanel() {
        files.getStyleClass().add("files");
        sourceScroll.setId("source-scroll");
        sourceScroll.setMinHeight(105);
        notes.getStyleClass().add("notes");
        notesScroll.setId("explanation-scroll");
        notesScroll.setAccessibleText("Detailed explanation for the selected file");
        notesScroll.setMinHeight(120);
        VBox guide = new VBox(rail(displayLabel("CODE EXPLANATION", 20), mono("SCROLL TO READ")), notesScroll);
        guide.getStyleClass().add("guide");
        guide.setMinHeight(155);
        VBox.setVgrow(notesScroll, Priority.ALWAYS);
        SplitPane split = new SplitPane(sourceScroll, guide);
        split.setOrientation(javafx.geometry.Orientation.VERTICAL);
        split.setDividerPositions(.46);
        split.getStyleClass().add("trace-split");
        VBox.setVgrow(split, Priority.ALWAYS);
        VBox panel = new VBox(0, rail(displayLabel("JAVA SOURCE", 26), mono("LIVE EXCERPTS")), files, split);
        panel.getStyleClass().addAll("panel", "trace");
        return panel;
    }

    private void refresh() {
        terminal.setText(session.transcript());
        terminal.positionCaret(terminal.getLength());
        prompt.setText(session.prompt());
        command.setAccessibleText(session.prompt());
        commandPassword.setAccessibleText("Terminal password");
        boolean masked = session.prompt().equals("Password");
        command.setVisible(!masked);
        commandPassword.setVisible(masked);
        role.setText(session.role());
        status.setText(session.status());
        status.getStyleClass().remove("error");
        if (session.error()) { status.getStyleClass().add("error"); }
        if (renderedTrace != session.trace()) {
            renderedTrace = session.trace();
            showExcerpt(0);
        }
    }

    private void showExcerpt(int selected) {
        DemoTrace trace = session.trace();
        files.getChildren().clear();
        for (int i = 0; i < trace.excerpts.length; i++) {
            int index = i;
            Button file = button(trace.excerpts[i].file(), i == selected);
            file.setOnAction(event -> showExcerpt(index));
            files.getChildren().add(file);
        }
        DemoTrace.Excerpt excerpt = trace.excerpts[selected];
        DemoTrace.Reading reading = excerpt.reading();
        code.getChildren().clear();
        String[] lines = reading.code().split("\n");
        for (int i = 0; i < lines.length; i++) {
            Label piece = mono(lines[i]);
            piece.getStyleClass().add("code-line");
            piece.setWrapText(true);
            piece.setMaxWidth(Double.MAX_VALUE);
            if (reading.highlights().contains(i)) {
                piece.getStyleClass().add("highlighted");
            }
            code.getChildren().add(piece);
        }
        Label title = displayLabel(excerpt.title(), 28);
        title.setWrapText(true);
        notes.getChildren().setAll(mono(trace.title + " / " + excerpt.file()), title);
        for (DemoTrace.Section section : reading.sections()) {
            Label heading = new Label(section.heading());
            heading.getStyleClass().add("note-heading");
            Label body = new Label(section.body());
            body.getStyleClass().add("note-body");
            notes.getChildren().add(new VBox(4, heading, body));
        }
        notesScroll.setVvalue(0);
        sourceScroll.setVvalue(0);
    }

    private static ScrollPane scroll(Node node) {
        ScrollPane pane = new ScrollPane(node);
        pane.setFitToWidth(true);
        pane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return pane;
    }

    private static VBox field(String caption, TextField input) {
        Label label = new Label(caption);
        label.setLabelFor(input);
        return new VBox(4, label, input);
    }

    private static HBox rail(Node title, Node marker) {
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox row = new HBox(8, title, space, marker);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("rail");
        return row;
    }

    private static Button button(String title, boolean primary) {
        Button button = new Button(title);
        button.getStyleClass().add(primary ? "primary" : "secondary");
        return button;
    }

    private static Label mono(String title) {
        Label label = new Label(title);
        label.getStyleClass().add("mono");
        return label;
    }

    private Label displayLabel(String title, double size) {
        Label label = new Label(title);
        label.setFont(Font.font(display.getFamily(), size));
        return label;
    }
}

import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicProgressBarUI;
import javax.swing.text.*;

// Native Swing window for the BowieConnect walkthrough.
public final class BowieSwing {
    private static final Color BLACK = Color.decode(DemoLook.BLACK);
    private static final Color DARK = Color.decode(DemoLook.DARK);
    private static final Color IVORY = Color.decode(DemoLook.IVORY);
    private static final Color INK = Color.decode(DemoLook.INK);
    private static final Color GOLD = Color.decode(DemoLook.GOLD);
    private static final Color MUTED = Color.decode(DemoLook.MUTED);
    private static final Color RULE = Color.decode(DemoLook.RULE);
    private static final Font DISPLAY = font("BarlowCondensed-Black.ttf", "SansSerif");
    private static final Font MONO = font("SpaceMono-Regular.ttf", "Monospaced").deriveFont(13f);
    private static final Font BODY = new Font("SansSerif", Font.PLAIN, 15);

    private DemoSession session;
    private DemoLock lock;
    private SwingWorker<DemoSession, Void> startupLoad;
    private Timer startupDelay;
    private Timer startupFade;
    private boolean splashReady;
    private final JFrame frame = new JFrame("BowieConnect — Swing");
    private final JTextArea terminal = area(true);
    private final JTextField command = field(false);
    private final JLabel prompt = label("", MUTED, MONO);
    private final JPanel terminalInput = column(BLACK);
    private final JButton send = button("Enter", true);
    private final JTextField username = field(true);
    private final JPasswordField password = password(true);
    private final JLabel role = label("", INK, MONO);
    private final JTextArea status = area(false);
    private final JPanel appContent = column(IVORY);
    private final JPanel appBody = new JPanel() {
        @Override public boolean isOptimizedDrawingEnabled() { return false; }
    };
    private final JLabel appTitle = label("SIGN IN.", INK, DISPLAY.deriveFont(65f));
    private final JTextPane code = new JTextPane();
    private final JPanel files = new JPanel(new GridLayout(0, 2, 4, 4));
    private final JTextPane explanation = new JTextPane();
    private JSplitPane traceSplit;
    private final Masthead masthead = new Masthead();
    private Timer animation;
    private int phase;
    private DemoTrace renderedTrace;

    private BowieSwing() {
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.setMinimumSize(new Dimension(990, 660));
        frame.setSize(1350, 850);
        frame.setLocationRelativeTo(null);
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setBackground(BLACK);
        page.setBorder(new EmptyBorder(8, 20, 20, 20));
        animation = new Timer(38, event -> { phase = (phase + 1) % 368; masthead.repaint(); });
        page.add(masthead(), BorderLayout.NORTH);
        page.add(workspace(), BorderLayout.CENTER);
        frame.setContentPane(page);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent event) { releaseResources(); }
        });
        frame.setVisible(true);
        animation.start();
        SwingUtilities.invokeLater(() -> traceSplit.setDividerLocation(.46));
        try {
            lock = new DemoLock();
        } catch (IOException exception) {
            failStartup(exception);
            return;
        }
        // Prepare the session in the background while the startup screen is visible.
        startupDelay = new Timer(DemoLook.STARTUP_MIN_MILLIS, event -> {
            splashReady = true;
            showSignInWhenReady();
        });
        startupDelay.setRepeats(false);
        startupLoad = new SwingWorker<>() {
            @Override protected DemoSession doInBackground() { return new DemoSession(); }

            @Override protected void done() {
                if (isCancelled() || !frame.isDisplayable()) { return; }
                try {
                    session = get();
                    showSignInWhenReady();
                } catch (ExecutionException exception) {
                    failStartup(exception.getCause());
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    failStartup(exception);
                }
            }
        };
        startupDelay.start();
        startupLoad.execute();
    }

    private JPanel startupScreen() {
        ImageIcon original = new ImageIcon(DemoLook.asset(DemoLook.STARTUP_LOGO).toString());
        JLabel logo = original.getIconWidth() > 0
                ? new JLabel(new ImageIcon(original.getImage().getScaledInstance(
                        DemoLook.STARTUP_LOGO_WIDTH, -1, Image.SCALE_SMOOTH)))
                : label("Bowie State University", INK, BODY.deriveFont(28f));
        logo.setName("startup-logo");
        logo.getAccessibleContext().setAccessibleName("Bowie State University");
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JProgressBar progress = new JProgressBar();
        progress.setName("startup-progress");
        progress.getAccessibleContext().setAccessibleName(DemoLook.STARTUP_MESSAGE);
        progress.setUI(new BasicProgressBarUI());
        progress.setIndeterminate(true);
        progress.setBorderPainted(false);
        progress.setOpaque(true);
        progress.setBackground(new Color(208, 166, 0));
        progress.setForeground(INK);
        progress.setPreferredSize(new Dimension(102, 4));
        progress.setMaximumSize(progress.getPreferredSize());
        progress.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel caption = label(DemoLook.STARTUP_MESSAGE, INK, MONO);
        caption.setAlignmentX(Component.CENTER_ALIGNMENT);
        JPanel center = column(GOLD);
        center.add(logo);
        center.add(Box.createVerticalStrut(30));
        center.add(progress);
        center.add(Box.createVerticalStrut(9));
        center.add(caption);
        JPanel splash = new JPanel(new GridBagLayout());
        splash.setName("bowie-startup");
        splash.setBackground(GOLD);
        splash.add(center);
        return splash;
    }

    private void showSignInWhenReady() {
        if (!splashReady || session == null || !frame.isDisplayable()) { return; }
        Component splash = appBody.getComponent(0);
        double scale = frame.getGraphicsConfiguration().getDefaultTransform().getScaleX();
        BufferedImage image = new BufferedImage(Math.max(1, (int) Math.ceil(splash.getWidth() * scale)),
                Math.max(1, (int) Math.ceil(splash.getHeight() * scale)), BufferedImage.TYPE_INT_RGB);
        Graphics2D capture = image.createGraphics();
        capture.scale(scale, scale);
        splash.printAll(capture);
        capture.dispose();

        // Composite the splash as one image over the live form to avoid gaps between frames.
        var cover = new JComponent() {
            private float opacity = 1;

            void fadeTo(float value) {
                opacity = value;
                repaint();
            }

            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D paint = (Graphics2D) graphics.create();
                paint.setComposite(AlphaComposite.SrcOver.derive(opacity));
                paint.drawImage(image, 0, 0, getWidth(), getHeight(), null);
                paint.dispose();
            }
        };
        cover.setName("bowie-startup");
        appBody.removeAll();
        appBody.add(cover);
        appBody.add(applicationView());
        rebuildApp();
        frame.validate();
        appBody.repaint();
        long began = System.nanoTime();
        long duration = DemoLook.STARTUP_FADE_MILLIS * 1_000_000L;
        startupFade = new Timer(16, event -> {
            float progress = (float) (System.nanoTime() - began) / duration;
            if (progress < 1) {
                cover.fadeTo(1 - progress * progress * (3 - 2 * progress));
                return;
            }
            startupFade.stop();
            appBody.remove(cover);
            refresh();
            command.setEnabled(true);
            send.setEnabled(true);
            appBody.revalidate();
            appBody.repaint();
            username.requestFocusInWindow();
        });
        startupFade.start();
    }

    private void failStartup(Throwable exception) {
        if (startupDelay != null) { startupDelay.stop(); }
        JOptionPane.showMessageDialog(frame, exception.getMessage(), "Could not start BowieConnect", JOptionPane.ERROR_MESSAGE);
        frame.dispose();
    }

    private void releaseResources() {
        if (startupDelay != null) { startupDelay.stop(); }
        if (startupLoad != null) { startupLoad.cancel(true); }
        if (startupFade != null) { startupFade.stop(); }
        if (animation != null) { animation.stop(); }
        if (lock != null) {
            try { lock.close(); }
            catch (IOException exception) { System.err.println(exception.getMessage()); }
            lock = null;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(BowieSwing::new);
    }

    private JPanel masthead() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BLACK);
        JPanel controls = new JPanel(new BorderLayout());
        controls.setBackground(BLACK);
        controls.add(label("COSC 113  /  SWING", MUTED, MONO), BorderLayout.WEST);
        JButton pause = button("Pause reflection", false);
        pause.addActionListener(event -> {
            if (animation.isRunning()) { animation.stop(); pause.setText("Resume reflection"); }
            else { animation.start(); pause.setText("Pause reflection"); }
        });
        controls.add(pause, BorderLayout.EAST);
        header.add(controls, BorderLayout.NORTH);
        header.add(masthead, BorderLayout.CENTER);
        header.add(label("Student Club Management  /  Live TXT demonstration", MUTED, MONO), BorderLayout.SOUTH);
        return header;
    }

    private JPanel workspace() {
        JPanel panels = new JPanel(new GridBagLayout());
        panels.setBackground(BLACK);
        GridBagConstraints position = new GridBagConstraints();
        position.fill = GridBagConstraints.BOTH;
        position.weighty = 1;
        JPanel[] sections = { terminalPanel(), appPanel(), tracePanel() };
        double[] widths = { .25, .40, .35 };
        for (int i = 0; i < sections.length; i++) {
            position.gridx = i;
            position.weightx = widths[i];
            sections[i].setPreferredSize(new Dimension(0, 0));
            panels.add(sections[i], position);
        }
        return panels;
    }

    private JPanel terminalPanel() {
        JPanel panel = section(BLACK);
        panel.add(rail("TERMINAL", label("JAVA", GOLD, MONO), BLACK, GOLD), BorderLayout.NORTH);
        panel.add(scroll(terminal), BorderLayout.CENTER);
        terminalInput.setBorder(new EmptyBorder(8, 12, 12, 12));
        command.setName("terminal-input");
        JPanel input = new JPanel(new BorderLayout(6, 0));
        input.setBackground(BLACK);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        prompt.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPasswordField secret = password(false);
        secret.setName("terminal-password");
        CardLayout cards = new CardLayout();
        JPanel fields = new JPanel(cards);
        fields.add(command, "text");
        fields.add(secret, "password");
        command.setEnabled(false);
        send.setEnabled(false);
        Runnable submit = () -> {
            if (!command.isEnabled()) { return; }
            boolean masked = session.prompt().equals("Password");
            boolean wasSignedIn = session.signedIn();
            char[] secretValue = masked ? secret.getPassword() : new char[0];
            session.submit(masked ? new String(secretValue) : command.getText());
            Arrays.fill(secretValue, '\0');
            command.setText("");
            secret.setText("");
            if (wasSignedIn != session.signedIn() || session.listed()) { rebuildApp(); }
            else if (session.prompt().equals("Password")) { username.setText(session.pendingUser()); }
            refresh();
            boolean nextMasked = session.prompt().equals("Password");
            cards.show(fields, nextMasked ? "password" : "text");
            (nextMasked ? secret : command).requestFocusInWindow();
        };
        command.addActionListener(event -> submit.run());
        secret.addActionListener(event -> submit.run());
        send.addActionListener(event -> submit.run());
        input.add(fields, BorderLayout.CENTER);
        input.add(send, BorderLayout.EAST);
        terminalInput.add(prompt);
        terminalInput.add(Box.createVerticalStrut(6));
        terminalInput.add(input);
        panel.add(terminalInput, BorderLayout.SOUTH);
        // Form sign-in and sign-out can also change the terminal prompt.
        prompt.addPropertyChangeListener("text", event -> {
            boolean masked = session.prompt().equals("Password");
            if (!masked) { secret.setText(""); }
            cards.show(fields, masked ? "password" : "text");
        });
        return panel;
    }

    private JPanel appPanel() {
        JPanel panel = section(IVORY);
        panel.add(rail("APPLICATION", role, IVORY, INK), BorderLayout.NORTH);
        appBody.setName("application-body");
        appBody.setLayout(new OverlayLayout(appBody));
        appBody.add(startupScreen());
        panel.add(appBody, BorderLayout.CENTER);
        return panel;
    }

    private JPanel applicationView() {
        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(IVORY);
        JPanel poster = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D paint = (Graphics2D) graphics.create();
                paint.setPaint(new LinearGradientPaint(0, 0, Math.max(1, getWidth()), getHeight() / 2f,
                        new float[]{0, .62f, 1}, new Color[]{GOLD, new Color(255, 233, 186), new Color(233, 214, 238)}));
                paint.fillRect(0, 0, getWidth(), getHeight());
                paint.dispose();
            }
        };
        poster.setBorder(new EmptyBorder(10, 15, 12, 12));
        poster.add(appTitle);
        body.add(poster, BorderLayout.NORTH);
        appContent.setBorder(new EmptyBorder(12, 14, 12, 14));
        body.add(scroll(appContent), BorderLayout.CENTER);
        status.setRows(2);
        body.add(status, BorderLayout.SOUTH);
        return body;
    }

    private void rebuildApp() {
        appContent.removeAll();
        appTitle.setText(session.signedIn() ? "THE CLUBS." : "SIGN IN.");
        if (!session.signedIn()) {
            username.setText("");
            password.setText("");
            appContent.add(formField("Username", username));
            appContent.add(Box.createVerticalStrut(10));
            appContent.add(formField("Password", password));
            JButton login = button("Sign in", true);
            Runnable signIn = () -> {
                char[] secret = password.getPassword();
                session.signIn(username.getText(), new String(secret));
                Arrays.fill(secret, '\0');
                password.setText("");
                if (session.signedIn()) { rebuildApp(); }
                refresh();
            };
            login.addActionListener(event -> signIn.run());
            password.addActionListener(event -> signIn.run());
            JButton fill = button("Fill sample admin", false);
            fill.addActionListener(event -> {
                username.setText("admin");
                password.setText("Admin113!");
                login.requestFocusInWindow();
            });
            appContent.add(Box.createVerticalStrut(14));
            appContent.add(actions(login, fill));
        } else {
            JButton signOut = button("Sign out", false);
            signOut.addActionListener(event -> { session.signOut(); rebuildApp(); refresh(); });
            if (session.canEdit()) {
                JButton list = button("List clubs", true);
                list.addActionListener(event -> { session.listClubs(); rebuildApp(); refresh(); });
                appContent.add(actions(list, signOut));
                if (session.listed()) {
                    for (Club club : session.entries()) { appContent.add(clubRow(club)); }
                }
            } else {
                appContent.add(actions(signOut));
                JTextArea note = area(false);
                note.setText("Club management is available to administrators in this walkthrough.");
                appContent.add(note);
            }
        }
        appContent.revalidate();
        appContent.repaint();
    }

    private JPanel clubRow(Club club) {
        JPanel row = new JPanel(new BorderLayout(9, 0));
        row.setBackground(IVORY);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, RULE));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        row.add(label(club.getId(), INK, MONO), BorderLayout.WEST);
        Font nameFont = DISPLAY.canDisplayUpTo(club.getName()) < 0
                ? DISPLAY.deriveFont(27f) : BODY.deriveFont(Font.BOLD, 22f);
        JLabel name = label(club.getName(), INK, nameFont);
        name.setToolTipText(club.getName());
        row.add(name, BorderLayout.CENTER);
        JButton rename = button("Rename", false);
        rename.getAccessibleContext().setAccessibleName("Rename " + club.getId());
        rename.addActionListener(event -> editClub(club));
        JPanel action = new JPanel(new GridBagLayout());
        action.setOpaque(false);
        action.add(rename);
        row.add(action, BorderLayout.EAST);
        return row;
    }

    private void editClub(Club club) {
        JTextField field = field(true);
        field.setName("club-name");
        field.setText(club.getName());
        JTextArea error = area(false);
        JPanel content = column(IVORY);
        content.add(formField("New club name", field));
        content.add(error);
        while (JOptionPane.showConfirmDialog(frame, content, "Rename " + club.getId(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            if (session.rename(club.getId(), field.getText())) { rebuildApp(); refresh(); showExcerpt(2); return; }
            error.setText(session.status());
            refresh();
        }
    }

    private JPanel tracePanel() {
        JPanel panel = section(DARK);
        JPanel top = column(DARK);
        top.add(rail("JAVA SOURCE", label("LIVE EXCERPTS", MUTED, MONO), DARK, IVORY));
        files.setBackground(DARK);
        files.setBorder(new EmptyBorder(4, 4, 4, 4));
        top.add(files);
        panel.add(top, BorderLayout.NORTH);
        code.setFont(MONO);
        code.setBackground(BLACK);
        code.setForeground(IVORY);
        code.setEditable(false);
        code.setBorder(new EmptyBorder(8, 8, 8, 8));
        JScrollPane source = scroll(code);
        source.setMinimumSize(new Dimension(0, 105));
        explanation.setName("code-explanation");
        explanation.getAccessibleContext().setAccessibleName("Detailed explanation for the selected file");
        explanation.setEditable(false);
        explanation.setBackground(DARK);
        explanation.setForeground(IVORY);
        explanation.setBorder(new EmptyBorder(11, 14, 17, 14));
        JScrollPane notes = scroll(explanation);
        notes.setName("explanation-scroll");
        JPanel guide = new JPanel(new BorderLayout());
        guide.setBackground(DARK);
        guide.setMinimumSize(new Dimension(0, 155));
        guide.add(rail("CODE EXPLANATION", label("SCROLL", MUTED, MONO.deriveFont(11f)), DARK, IVORY),
                BorderLayout.NORTH);
        guide.add(notes, BorderLayout.CENTER);
        traceSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, source, guide);
        traceSplit.setResizeWeight(.46);
        traceSplit.setContinuousLayout(true);
        traceSplit.setDividerSize(5);
        traceSplit.setBorder(null);
        panel.add(traceSplit, BorderLayout.CENTER);
        return panel;
    }

    private void refresh() {
        terminal.setFont(readableMono(session.transcript()));
        terminal.setText(session.transcript());
        terminal.setCaretPosition(terminal.getDocument().getLength());
        prompt.setText(session.prompt());
        role.setText(session.role());
        status.setForeground(session.error() ? new Color(143, 26, 43) : INK);
        status.setText(session.status());
        if (renderedTrace != session.trace()) {
            renderedTrace = session.trace();
            showExcerpt(0);
        }
    }

    private void showExcerpt(int selected) {
        DemoTrace trace = session.trace();
        files.removeAll();
        for (int i = 0; i < trace.excerpts.length; i++) {
            int index = i;
            JButton file = button(trace.excerpts[i].file(), i == selected);
            file.setFont(MONO.deriveFont(10f));
            file.addActionListener(event -> showExcerpt(index));
            files.add(file);
        }
        files.revalidate();
        files.repaint();
        DemoTrace.Excerpt excerpt = trace.excerpts[selected];
        DemoTrace.Reading reading = excerpt.reading();
        code.getHighlighter().removeAllHighlights();
        code.setFont(readableMono(reading.code()));
        code.setText(reading.code());
        String[] lines = reading.code().split("\n");
        int start = 0;
        for (int i = 0; i < lines.length; i++) {
            int end = start + lines[i].length();
            if (reading.highlights().contains(i)) {
                try {
                    code.getHighlighter().addHighlight(start, end,
                            new DefaultHighlighter.DefaultHighlightPainter(new Color(68, 51, 20)));
                } catch (BadLocationException exception) { throw new IllegalStateException(exception); }
            }
            start = end + 1;
        }
        code.setCaretPosition(0);
        explanation.setText("");
        addNote(trace.title + " / " + excerpt.file() + "\n", MUTED, MONO.deriveFont(11f));
        addNote(excerpt.title() + "\n\n", IVORY, DISPLAY.deriveFont(28f));
        for (DemoTrace.Section section : reading.sections()) {
            addNote(section.heading() + "\n", GOLD, BODY.deriveFont(Font.BOLD));
            addNote(section.body() + "\n\n", IVORY, BODY);
        }
        explanation.setCaretPosition(0);
    }

    private void addNote(String text, Color color, Font font) {
        StyledDocument document = explanation.getStyledDocument();
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setFontFamily(style, font.getFamily());
        StyleConstants.setFontSize(style, font.getSize());
        StyleConstants.setBold(style, font.isBold());
        StyleConstants.setForeground(style, color);
        StyleConstants.setLineSpacing(style, .14f);
        try {
            int start = document.getLength();
            document.insertString(start, text, style);
            document.setParagraphAttributes(start, text.length(), style, false);
        } catch (BadLocationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static Font font(String file, String fallback) {
        try { return Font.createFont(Font.TRUETYPE_FONT, DemoLook.asset(file).toFile()); }
        catch (Exception exception) { return new Font(fallback, Font.BOLD, 15); }
    }

    private static Font readableMono(String text) {
        return MONO.canDisplayUpTo(text) < 0 ? MONO : new Font("Monospaced", Font.PLAIN, 13);
    }

    private static JPanel column(Color background) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(background);
        return panel;
    }

    private static JPanel section(Color background) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(background);
        panel.setBorder(BorderFactory.createLineBorder(RULE));
        return panel;
    }

    private static JLabel label(String text, Color color, Font font) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(font);
        return label;
    }

    private static JPanel rail(String title, JLabel marker, Color background, Color text) {
        JPanel rail = new JPanel(new BorderLayout(8, 0));
        rail.setBackground(background);
        rail.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, RULE), new EmptyBorder(6, 12, 6, 12)));
        rail.add(label(title, text, DISPLAY.deriveFont(26f)), BorderLayout.WEST);
        rail.add(marker, BorderLayout.EAST);
        rail.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        return rail;
    }

    private static JTextArea area(boolean dark) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(dark ? DARK : IVORY);
        area.setForeground(dark ? IVORY : INK);
        area.setFont(dark ? MONO : BODY);
        area.setBorder(new EmptyBorder(6, 8, 6, 8));
        return area;
    }

    private static JScrollPane scroll(Component child) {
        JScrollPane scroll = new JScrollPane(child);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    private static JTextField field(boolean light) {
        JTextField field = new JTextField();
        styleField(field, light);
        return field;
    }

    private static JPasswordField password(boolean light) {
        JPasswordField field = new JPasswordField();
        styleField(field, light);
        return field;
    }

    private static void styleField(JTextField field, boolean light) {
        field.setBackground(light ? Color.WHITE : DARK);
        field.setForeground(light ? INK : IVORY);
        field.setCaretColor(light ? INK : GOLD);
        field.setFont(BODY);
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(RULE),
                new EmptyBorder(8, 9, 8, 9)));
    }

    private static JPanel formField(String title, JTextField field) {
        JPanel row = column(IVORY);
        JLabel caption = label(title, INK, BODY.deriveFont(Font.BOLD));
        caption.setLabelFor(field);
        row.add(caption);
        row.add(field);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
    }

    private static JButton button(String title, boolean primary) {
        JButton button = new JButton(title);
        button.setBackground(primary ? GOLD : IVORY);
        button.setForeground(INK);
        button.setOpaque(true);
        button.setFont(BODY.deriveFont(13f));
        button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(RULE),
                new EmptyBorder(7, 8, 7, 8)));
        return button;
    }

    private static JPanel actions(JButton... buttons) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 5));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBackground(IVORY);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        for (JButton button : buttons) { row.add(button); }
        return row;
    }

    // Paints a moving pearlescent tint over the black masthead.
    private final class Masthead extends JPanel {
        Masthead() { setPreferredSize(new Dimension(1, 135)); }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(BLACK);
            g.fillRect(0, 0, getWidth(), getHeight());
            double progress = phase / 368.0;
            float center = (float) (getWidth() * (-.12 + 1.24 * progress));
            float radius = Math.max(1, getWidth() * .44f);
            int alpha = (int) (103 * DemoLook.reflection(progress));
            g.setPaint(new RadialGradientPaint(new Point2D.Float(center, 68), radius,
                    new float[]{0, .55f, 1}, new Color[]{new Color(211, 172, 230, alpha),
                    new Color(255, 207, 100, alpha / 3), new Color(0, 0, 0, 0)}));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setFont(DISPLAY.deriveFont((float) Math.min(118, getWidth() / 10.0)));
            int baseline = Math.round(getHeight() * .77f);
            g.setColor(IVORY);
            g.drawString("BOWIE", 0, baseline);
            int start = g.getFontMetrics().stringWidth("BOWIE") + 8;
            g.setPaint(new LinearGradientPaint(center - 260, 0, center + 260, getHeight(),
                    new float[]{0, .32f, .55f, .75f, 1},
                    new Color[]{GOLD, new Color(255, 243, 204), new Color(231, 211, 240),
                    new Color(183, 213, 242), GOLD}));
            g.drawString("CONNECT", start, baseline);
            g.dispose();
        }
    }
}

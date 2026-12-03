BowieConnect / Native desktop demonstration

Launch either version from the repository root in IntelliJ's Terminal:

  ./gui/run-demo.sh javafx
  ./gui/run-demo.sh swing

Both launchers were tested with Temurin JDK 25. Swing is included with the
JDK. For JavaFX, install a JavaFX 25 SDK matching your OS and processor,
then set JAVAFX_LIB to the absolute path of its lib directory. The launcher
also detects gui/.sdk/javafx-sdk-25.0.5.1/lib when present locally.
JavaFX SDK: https://gluonhq.com/products/javafx/
JavaFX setup: https://openjfx.io/openjfx-docs/

Both versions show the official Bowie State University logo on gold inside
the center Application panel while the demo data loads. The Terminal and
Java Source panels are already visible. Sign in replaces the logo after
the files are ready and the logo has been visible briefly.
Bowie State University logo source:
https://bowiestate.edu/about/administration-and-governance/division-of-university-marketing-communications-and-events/university-relations-and-marketing/brand-and-identity-standards/logo-downloads/web-downloads.php

Walkthrough
1. Choose Fill sample admin and Sign in. Or type the sample username and
   password in the embedded terminal. Its password prompt is masked.
2. Select List clubs in the application or enter 1 in the terminal.
3. Select Rename next to C001, enter a new name and save it. From the
   terminal, enter 4, then C001, then the new club name.
4. Select a file on the right. Its guide describes the class's job, why it
   participates in the action, each highlighted line group, the Java lesson
   it relates to, and what to remember. Scroll the Code Explanation pane
   separately from the source. Drag the divider to give either pane more
   room. For a rename, compare ClubManagement.java, ClubFile.java and
   clubs.txt. The TXT tab reads the exact file on disk.
5. Close the window and run the same launcher again. Sign in and list
   clubs to confirm the new name persisted.
6. Use Pause reflection if you want a still image while explaining.

Default demo files
  JavaFX: .demo-data/javafx/clubs.txt
  Swing:  .demo-data/swing/clubs.txt

Each variant seeds its own separate copy on first launch, so either can run
independently and remember its edits. Both versions use the same account,
access and club classes. The source viewer follows the active action and
reads local source files. It is an explanation of the relevant code, not
a debugger or a trace of every executed line.

The desktop scope is sign-in, administrator club listing, club renaming,
and TXT persistence. The other coursework modules run through Main.java.

Verification
  ./gui/run-demo.sh swing --check
  ./gui/run-demo.sh javafx --check

Run the checks on a desktop session. The checks launch native windows
with disposable copies of the TXT files. The original console data stays
in the project root. Barlow Condensed and Space Mono are distributed with
their OFL license notices in gui/assets/.

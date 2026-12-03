# BowieConnect

COSC 113 university student club and activity management system. This branch contains the Java console project and the JavaFX and Swing desktop demos for team review.

## Run the project

Open the **repository root** in IntelliJ IDEA. Select JDK 25 under **File → Project Structure → Project**, then run the shared **BowieConnect** configuration. The entry point is [Main.java](src/Main.java). Keep the working directory at the repository root so the console can find its TXT files.

| Version | Run from the repository root | What it covers |
| --- | --- | --- |
| Console | `javac -encoding UTF-8 -d out src/*.java` then `java -cp out Main` | Full coursework project |
| Swing | `./gui/run-demo.sh swing` | Sign-in, club listing, renaming, live TXT and code views |
| JavaFX | `./gui/run-demo.sh javafx` | Same demo in JavaFX |

Swing uses the JDK. To run JavaFX, install a [JavaFX 25 SDK](https://gluonhq.com/products/javafx/) for your operating system and architecture, then point the launcher to its `lib` directory.

```bash
export JAVAFX_LIB="/absolute/path/to/javafx-sdk-25/lib"
./gui/run-demo.sh javafx
```

Run the desktop commands in Bash on a machine with a graphical desktop. If you have more than one JDK, set `JAVA_HOME` to your JDK 25 directory. See the [desktop walkthrough](gui/README.txt) for the exact demo clicks and test commands.

For either desktop app, click **Fill sample admin**, **Sign in**, and **List clubs**. Rename a club and open the **clubs.txt** tab to see the saved row. The desktop launchers use their own copies under `.demo-data/`, so those edits are separate from the console data.

## Find the code

| What you want to see | Start here |
| --- | --- |
| Program startup and console menus | [Main.java](src/Main.java), [BowieConnect.java](src/BowieConnect.java) |
| Login, user roles, and club permissions | [User.java](src/User.java), [AccountManagement.java](src/AccountManagement.java), [AccessControl.java](src/AccessControl.java) |
| Club records and TXT storage | [Club.java](src/Club.java), [ClubManagement.java](src/ClubManagement.java), [ClubFile.java](src/ClubFile.java), [clubs.txt](clubs.txt) |
| Students, faculty, and memberships | [StudentManagement.java](src/StudentManagement.java), [FacultyManagement.java](src/FacultyManagement.java), [MembershipManagement.java](src/MembershipManagement.java) |
| Activities, rooms, and attendance | [ActivityManagement.java](src/ActivityManagement.java), [CampusLocationManagement.java](src/CampusLocationManagement.java), [ActivityRegistrationManagement.java](src/ActivityRegistrationManagement.java) |
| Meetings, mentor feedback, and elections | [MeetingManagement.java](src/MeetingManagement.java), [MentorFeedbackManagement.java](src/MentorFeedbackManagement.java), [ElectionManagement.java](src/ElectionManagement.java) |
| JavaFX and Swing windows | [BowieFx.java](gui/javafx/BowieFx.java), [BowieSwing.java](gui/swing/BowieSwing.java) |
| Shared desktop session and code explanations | [DemoSession.java](gui/shared/DemoSession.java), [DemoTrace.java](gui/shared/DemoTrace.java) |

Each console module uses model classes for records, management classes for rules, and file classes for TXT storage. The desktop windows call the same account and club classes. The demo highlights relevant source lines as you work.

## Data and tests

The TXT files at the repository root contain fictional classroom records. Example accounts are `admin` / `Admin113!`, `mentor` / `Mentor113!`, `officer` / `Officer113!`, and `member` / `Member113!`. The sample election E001 is closed following the rehearsal.

- [Console regression tests](tests/) use temporary copies of the data. The Python scripts currently use the development Mac’s Temurin path.
- [Desktop checks](gui/tests/) run with `./gui/run-demo.sh swing --check` or `./gui/run-demo.sh javafx --check` in a desktop session.
- [Simplification notes](SIMPLIFICATION_NOTES.txt) explain the course-style changes to file I/O and date validation.
- [Reports and revision notes](BowieConnect/) include earlier drafts. Use this README for the current layout and desktop launch instructions.

ChatGPT and Codex assisted with implementation, explanations, tests, and reporting. Maxime reviewed the work and performed the guided manual demonstration.

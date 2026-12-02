# BowieConnect — console implementation for review

COSC 113 University Student Club and Activity Management System.
This branch contains Maxime’s implementation for team review. The application is integrated into the repository’s original src layout.
Nothing has been merged into master.

## Run in IntelliJ IDEA

Open the repository root **Project_COSC113**, not its documentation subfolder.
The application sources are now in the root `src/`, and all 13 data TXT files
are in the repository root. The original root Main was an empty starter;
it is now the application entry point. There is only one source Main.java.

1. Open the root folder as a project and allow IntelliJ to load it.
2. In Project Structure, select an installed JDK (18 or newer for default UTF-8; tested with 25).
   The inherited project setting names openjdk-26; select your local JDK if
   IntelliJ reports that this SDK is unavailable.
3. Select the shared **BowieConnect** run configuration and click Run.
   It uses `Main` in module `Project_COSC113` and the repository root as its
   working directory. Alternatively, run `src/Main.java` with that same directory.

From a terminal in the repository root:

```sh
javac -d out src/*.java
java -cp out Main
```

Reports and study notes remain in `BowieConnect/`. Any older document referring
to `BowieConnect/src` describes the previous layout; use root `src` now.
The Java business logic and demonstration records are unchanged by this move.

## Fictional demonstration accounts

| Username | Password | Role |
| --- | --- | --- |
| admin | Admin113! | Administrator |
| mentor | Mentor113! | Faculty mentor |
| officer | Officer113! | Club officer |
| member | Member113! | Club member |

These credentials and all included records are classroom demonstration data.
This is a single-instance console simulation, not production authentication.

## Included work

- 42 commented Java classes: accounts, permissions, clubs, membership,
  activities, locations, meetings, attendance, reports, mentor feedback, elections.
- TXT persistence with input validation and fixed-size object arrays.
- English project report in Word and text; resource list still to be completed.
- French revision notes and demonstration guide.
- Python verification scripts (external to the Java application).

## Current data and testing

The data reflects the completed manual rehearsal: CD01 was added, MX01 has
attendance and a report, FB003 was added, and E001 is now CLOSED. Use a new
election to rehearse voting; the application does not reopen closed elections.
Dates in the sample activities are in December 2026.

The 276 automated regression checks pass on the simplified implementation.
Tests normalize temporary fixture copies (including restoring E001 to DRAFT),
so they do not reset the live demonstration data. Write failures are tested
with read-only TXT files. Test scripts currently target the development Mac's
Temurin 25 path; adapt JDK on other machines.

## Simplified course-style implementation

See [SIMPLIFICATION_NOTES.txt](SIMPLIFICATION_NOTES.txt) for the exact changes,
course-example connections, remaining library call and direct-write tradeoff.
Older detailed PDFs and the Word report describe the previous implementation;
their line numbers and temporary-file/date-validation explanations are stale.


## Review and remaining deliverables

Compare with teammates’ implementations before choosing what to integrate.
Review actual contributions for presentation credit. The UML, slides, video,
and final submission packaging remain to be prepared. Swing/JavaFX is not
implemented. See the report for limitations, including plaintext passwords and
local-file access to election tallies.

ChatGPT/Codex assisted with implementation, explanations, testing, and reporting;
Maxime reviewed the work and performed the guided manual demonstration.

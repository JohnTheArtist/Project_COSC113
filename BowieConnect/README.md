# BowieConnect — console implementation for review

COSC 113 University Student Club and Activity Management System.
This branch contains Maxime’s implementation for team review. The existing
repository project is preserved outside this folder. Nothing has been merged.

## Run in IntelliJ IDEA

Open **this BowieConnect folder as a separate project**, select an installed
JDK (developed with Temurin 25), and run `src/Main.java`. Set the working
directory to this folder so the TXT files can be loaded. Do not run the
repository root Main.java expecting this application.

From a terminal in this folder:

```sh
javac -d out src/*.java
java -cp out Main
```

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

The 276 automated checks passed on the earlier sample dataset. Several scripts
assume that original dataset (including E001 in DRAFT), so running them against
these post-demonstration records may fail fixture assumptions. They use temporary
copies and do not modify the original TXT data. Their JDK path currently targets
the development Mac and must be adapted on other machines.

## Review and remaining deliverables

Compare with teammates’ implementations before choosing what to integrate.
Review actual contributions for presentation credit. The UML, slides, video,
and final submission packaging remain to be prepared. Swing/JavaFX is not
implemented. See the report for limitations, including plaintext passwords and
local-file access to election tallies.

ChatGPT/Codex assisted with implementation, explanations, testing, and reporting;
Maxime reviewed the work and performed the guided manual demonstration.

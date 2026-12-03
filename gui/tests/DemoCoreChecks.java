import java.nio.file.Files;
import java.nio.file.Path;

// Exercises the shared logic against disposable files without a window.
public final class DemoCoreChecks {
    public static void main(String[] args) throws Exception {
        DemoSession demo = new DemoSession();
        String original = Files.readString(Path.of("clubs.txt"));
        demo.signIn("admin", "incorrect");
        check(!demo.signedIn(), "invalid password rejected");
        String[][] restricted = {{"member", "Member113!"}, {"mentor", "Mentor113!"}, {"officer", "Officer113!"}};
        for (String[] account : restricted) {
            demo.signIn(account[0], account[1]);
            check(demo.signedIn() && !demo.canEdit(), account[0] + " permissions");
            demo.listClubs();
            check(demo.entries().length == 0 && !demo.rename("C001", "Unauthorized"),
                    account[0] + " cannot list or rename clubs");
            demo.signOut();
        }
        check(Files.readString(Path.of("clubs.txt")).equals(original), "protected file is unchanged");
        demo.submit("admin");
        check(demo.prompt().equals("Password"), "terminal switches to masked entry");
        demo.submit("Admin113!");
        check(demo.canEdit() && !demo.transcript().contains("Admin113!"), "admin session without password echo");
        demo.submit("1");
        check(demo.listed() && demo.entries().length > 0, "club array rendered");
        check(!demo.rename("NO-SUCH-CLUB", "Unknown"), "unknown club ID rejected");
        check(!demo.rename("C001", "  "), "blank value rejected");
        check(!demo.rename("C001", "Invalid|Name"), "TXT separator rejected");
        check(!demo.rename("C001", "Invalid\nName"), "multiline value rejected");
        check(demo.rename("C001", "Verified Campus Club"), "rename saved");
        check(Files.readString(Path.of("clubs.txt")).contains("C001|Verified Campus Club"), "TXT changed");
        checkRenameRollback(demo);
        DemoSession restarted = new DemoSession();
        restarted.signIn("admin", "Admin113!");
        restarted.listClubs();
        check(restarted.transcript().contains("C001 - Verified Campus Club"), "rename reloads from disk");
        check(DemoTrace.RENAME.excerpts[1].text().contains("writer.write"), "real Java source is displayed");
        try (DemoLock first = new DemoLock()) {
            try (DemoLock second = new DemoLock()) {
                throw new AssertionError("A second writer should be blocked");
            } catch (java.io.IOException expected) {
                System.out.println("PASS demo data folder lock");
            }
        }
    }

    private static void checkRenameRollback(DemoSession demo) throws Exception {
        Path file = Path.of("clubs.txt");
        Path backup = Files.createTempFile(Path.of("."), "clubs-check-", ".txt");
        Files.delete(backup);
        Files.move(file, backup);
        try {
            // A directory at the TXT path reliably makes FileWriter fail.
            Files.createDirectory(file);
            check(!demo.rename("C001", "Must Roll Back"), "unwritable TXT reports save failure");
            check(demo.entries()[0].getName().equals("Verified Campus Club"), "failed save restores old name");
        } finally {
            if (Files.isDirectory(file)) { Files.delete(file); }
            Files.move(backup, file);
        }
        check(Files.readString(file).contains("C001|Verified Campus Club"), "failed write leaves saved record intact");
    }

    private static void check(boolean condition, String name) {
        if (!condition) { throw new AssertionError(name); }
        System.out.println("PASS " + name);
    }
}

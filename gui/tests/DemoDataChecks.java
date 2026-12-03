import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Exercises startup data, boundary sizes, source fallbacks and the file lock.
public final class DemoDataChecks {
    private static int passed;
    private static final String[] REQUIRED = {
        "clubs.txt", "students.txt", "faculty.txt", "memberships.txt", "users.txt", "club_assignments.txt"
    };

    public static void main(String[] args) throws Exception {
        if (!Files.isRegularFile(Path.of(".bowie-check-fixture"))) {
            throw new IllegalStateException("Run the checks through run-demo.sh --check.");
        }
        Map<Path, byte[]> seed = new LinkedHashMap<>();
        for (String file : REQUIRED) { seed.put(Path.of(file), Files.readAllBytes(Path.of(file))); }
        try {
            for (String file : REQUIRED) {
                Path path = Path.of(file);
                Files.delete(path);
                assertStartupRefused("missing " + file);
                require(!Files.exists(path), "failed startup does not create " + file);
                Files.write(path, seed.get(path));
            }
            rejectRecord("clubs.txt", "bad record\n", "malformed club record");
            rejectRecord("clubs.txt", "C1|One\nc1|Duplicate\n", "duplicate case-insensitive club ID");
            rejectRecord("users.txt", "test-admin|pass|ROOT|-\n", "unknown role refuses startup");
            rejectRecord("users.txt", "member|pass|MEMBER|S002\n", "missing administrator refuses startup");
            rejectRecord("club_assignments.txt", "mentor|MISSING\n", "broken club assignment refuses startup");
            rejectRecord("memberships.txt", "S999|C001\n", "broken student membership refuses startup");
            restore(seed);
            prepareIsolatedDirectory(0);
            DemoSession empty = admin();
            empty.listClubs();
            require(empty.entries().length == 0 && empty.status().equals("No clubs available."),
                    "empty but valid club directory reports no clubs");
            prepareIsolatedDirectory(100);
            DemoSession full = admin();
            full.listClubs();
            require(full.entries().length == 100 && full.transcript().contains("T099 - Club 99"),
                    "array accepts exactly 100 clubs");
            require(full.rename("t099", "Last club renamed") &&
                    Files.readAllLines(Path.of("clubs.txt")).get(99).equals("T099|Last club renamed"),
                    "last occupied array position writes correctly");
            prepareIsolatedDirectory(101);
            assertStartupRefused("array rejects 101 clubs");
            restore(seed);
            String source = System.getProperty("bowie.source");
            System.setProperty("bowie.source", Path.of("missing-source").toAbsolutePath().toString());
            require(DemoTrace.LOGIN.excerpts[0].text().startsWith("Cannot read "), "missing Java source has readable fallback");
            System.setProperty("bowie.source", source);
            require(DemoTrace.LOGIN.excerpts[0].text().contains("public User authenticate"), "real source is restored");
            verifyGuideLineGroups();
            assertSeparateProcessLock();
            for (Map.Entry<Path, byte[]> file : seed.entrySet()) {
                require(java.util.Arrays.equals(Files.readAllBytes(file.getKey()), file.getValue()),
                        file.getKey() + " fixture restored byte for byte");
            }
        } finally {
            restore(seed);
        }
        System.out.println(passed + " desktop data checks passed.");
    }

    private static void rejectRecord(String file, String contents, String scenario) throws IOException {
        Path path = Path.of(file);
        byte[] original = Files.readAllBytes(path);
        try {
            Files.writeString(path, contents);
            assertStartupRefused(scenario);
        } finally { Files.write(path, original); }
    }

    private static void assertStartupRefused(String scenario) {
        try {
            new DemoSession();
            throw new AssertionError("Startup should refuse: " + scenario);
        } catch (IllegalStateException expected) {
            require(expected.getMessage().contains("demo data could not be loaded"), scenario);
        }
    }

    private static void prepareIsolatedDirectory(int count) throws IOException {
        List<String> rows = new ArrayList<>();
        for (int i = 0; i < count; i++) { rows.add(String.format("T%03d|Club %d", i, i)); }
        Files.write(Path.of("clubs.txt"), rows);
        Files.writeString(Path.of("memberships.txt"), "");
        Files.writeString(Path.of("club_assignments.txt"), "");
        Files.writeString(Path.of("users.txt"), "test-admin|pass|ADMIN|-\n");
    }

    private static DemoSession admin() {
        DemoSession session = new DemoSession();
        session.signIn("test-admin", "pass");
        require(session.canEdit(), "boundary fixture permits administrator sign-in");
        return session;
    }

    private static void assertSeparateProcessLock() throws IOException, InterruptedException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = System.getProperty("java.class.path");
        try (DemoLock first = new DemoLock()) {
            Process second = new ProcessBuilder(java, "-cp", classpath, "DemoDataChecks$LockProbe").start();
            require(second.waitFor() == 12, "process from another JVM cannot acquire the same directory");
        }
        Process next = new ProcessBuilder(java, "-cp", classpath, "DemoDataChecks$LockProbe").start();
        require(next.waitFor() == 0, "a new JVM can open the directory after release");
    }

    public static final class LockProbe {
        public static void main(String[] args) {
            try (DemoLock ignored = new DemoLock()) { }
            catch (IOException exception) { System.exit(12); }
        }
    }

    private static void restore(Map<Path, byte[]> seed) throws IOException {
        for (Map.Entry<Path, byte[]> file : seed.entrySet()) { Files.write(file.getKey(), file.getValue()); }
    }

    private static void verifyGuideLineGroups() {
        for (DemoTrace trace : DemoTrace.values()) {
            for (DemoTrace.Excerpt excerpt : trace.excerpts) {
                long expected = java.util.Arrays.stream(excerpt.groups()).filter(group -> group != null).count();
                DemoTrace.Reading reading = excerpt.reading();
                long actual = reading.sections().stream().filter(section -> section.heading().startsWith("Line")).count();
                require(actual == expected && (expected == 0 || !reading.highlights().isEmpty()),
                        trace.title + " / " + excerpt.file() + " matches all annotated line groups");
            }
        }
    }

    private static void require(boolean result, String scenario) {
        if (!result) { throw new AssertionError(scenario); }
        passed++;
        System.out.println("PASS " + scenario);
    }
}

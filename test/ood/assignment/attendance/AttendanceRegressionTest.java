package ood.assignment.attendance;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import ood.assignment.classes.ClassSchedule;

/** Run with java ood.assignment.attendance.AttendanceRegressionTest. No account data is used. */
public final class AttendanceRegressionTest {
    @org.junit.Test public void regressionSuite() throws Exception { main(new String[0]); }
    private static int checks;

    public static void main(String[] args) throws Exception {
        check(ClassSchedule.parse("2020-01-01 9:00 - 11:00").endsAt()
                .equals(LocalDateTime.of(2020, 1, 1, 11, 0)), "daytime end");
        check(ClassSchedule.parse("2020-01-01 23:00 - 01:00").endsAt()
                .equals(LocalDateTime.of(2020, 1, 2, 1, 0)), "overnight end");
        for (String invalid : new String[]{"2020-01-01 18:30", "9:00 - 11:00",
                "2020-02-30 10:00 - 11:00", "2020-01-01 25:00 - 26:00",
                "2020-01-01 10:00 - 10:00", ""}) {
            rejects(() -> ClassSchedule.parse(invalid));
        }
        Path dir = Files.createTempDirectory("attendance-regression-");
        try {
            AttendanceService service = new AttendanceService(dir);
            check(service.sessions().isEmpty(), "missing class file");
            check(service.records().isEmpty(), "missing attendance file");
            String future = LocalDate.now(AttendanceService.ACADEMY_ZONE).plusDays(2).toString();
            Files.writeString(dir.resolve("classes.txt"),
                    "C01, Karate, Ken, 2020-01-01 09:00 - 11:00, 10, 2, 20\n"
                    + "C02, Future, Ken, " + future + " 09:00 - 11:00, 10, 1, 20\n"
                    + "C03, Legacy, Ken, 2020-01-01 18:30, 10, 1, 20\n"
                    + "C04, Overnight, Ken, 2020-01-01 23:00 - 01:00, 10, 1, 20\n");
            Files.writeString(dir.resolve("enrollment.txt"),
                    "alice, C01, active, 2020-01-01\n"
                    + "bob, C01, active, 2020-01-01\n"
                    + "cancelled, C01, cancelled, 2020-01-01\n"
                    + "alice, C02, active, 2020-01-01\n"
                    + "alice, C03, active, 2020-01-01\n"
                    + "alice, C04, active, 2020-01-01\n");
            check(service.sessions().size() == 4, "legacy class still visible");
            check(service.sessions().get(0).hasFinished(), "past class is open");
            check(!service.sessions().get(1).hasFinished(), "future class blocked");
            check(!service.sessions().get(2).hasFinished(), "missing end blocked");
            check(service.registeredStudents("c01").equals(java.util.List.of("alice", "bob")), "active roster");
            service.save("c01", Map.of("alice", AttendanceService.Status.PRESENT,
                    "bob", AttendanceService.Status.ABSENT));
            check(service.records().size() == 2, "save and reload");
            check(service.canRate("alice", "C01"), "present can rate");
            check(!service.canRate("bob", "C01"), "absent cannot rate");
            service.save("C01", Map.of("bob", AttendanceService.Status.LATE));
            check(service.records().size() == 2, "correction replaces existing record");
            check(service.canRate("bob", "c01"), "late can rate");
            String before = Files.readString(dir.resolve("attendance.txt"));
            rejects(() -> service.save("C02", Map.of("alice", AttendanceService.Status.PRESENT)));
            rejects(() -> service.save("C03", Map.of("alice", AttendanceService.Status.PRESENT)));
            rejects(() -> service.save("missing", Map.of("alice", AttendanceService.Status.PRESENT)));
            rejects(() -> service.save("C01", Map.of("cancelled", AttendanceService.Status.PRESENT)));
            Map<String, AttendanceService.Status> nullStatus = new HashMap<>();
            nullStatus.put("alice", null);
            rejects(() -> service.save("C01", nullStatus));
            check(Files.readString(dir.resolve("attendance.txt")).equals(before), "rejected saves preserve records");
            Files.writeString(dir.resolve("enrollment.txt"), "");
            service.save("C01", Map.of("alice", AttendanceService.Status.LATE));
            check(service.records().size() == 2, "historical correction preserves other student");
            Files.writeString(dir.resolve("attendance.txt"), "bad row\n");
            try {
                service.records();
                throw new AssertionError("invalid attendance accepted");
            } catch (IOException expected) {
                checks++;
            }
            check(Files.readString(dir.resolve("attendance.txt")).equals("bad row\n"), "malformed file preserved");
        } finally {
            try (var paths = Files.walk(dir)) {
                for (Path p : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(p);
            }
        }
        System.out.println("Passed " + checks + " attendance regression checks.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    private static void rejects(RunnableIO task) throws Exception {
        try {
            task.run();
        } catch (IllegalArgumentException | java.time.format.DateTimeParseException expected) {
            checks++;
            return;
        }
        throw new AssertionError("invalid input accepted");
    }

    private interface RunnableIO { void run() throws Exception; }
}

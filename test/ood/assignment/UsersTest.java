package ood.assignment;

import java.nio.file.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import ood.assignment.classes.EnrollmentService;
import org.junit.Before;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import org.junit.Test;
import static org.junit.Assert.*;

/** Student workflow regression tests; all records live in a temporary directory. */
public class UsersTest {
    @Rule public TemporaryFolder tempFolder = new TemporaryFolder();
    private Path root, mirror;
    private EnrollmentService service;

    @Before public void setup() throws Exception {
        root=Files.createDirectory(tempFolder.getRoot().toPath().resolve("Project"));
        Path inner=Files.createDirectory(root.resolve("Project"));
        Files.writeString(root.resolve("build.xml"), "");
        Files.writeString(inner.resolve("build.xml"), "");
        mirror=inner.resolve("classes.txt");
        String future=LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur")).plusDays(5).toString();
        List<String> rows=List.of(
                "C1, Karate, ken, "+future+" 09:00 - 11:00, 2, 0, 20",
                "C2, Wushu, ken, "+future+" 13:00 - 14:00, 2, 0, 30",
                "STOP, Cancelled, ken, "+future+" 09:00 - 11:00, 2, 0, 20, Cancelled",
                "OLD, Past, ken, 2020-01-01 09:00 - 11:00, 2, 0, 20");
        Files.write(root.resolve("classes.txt"), rows);Files.write(mirror, rows);
        Files.writeString(root.resolve("enrollment.txt"), "");
        service=new EnrollmentService(root);
    }
    @Test public void rejectsCancelledAndPastClassesWithoutSaving() throws Exception {
        String before=Files.readString(root.resolve("classes.txt"));
        assertThrows(IllegalArgumentException.class,()->service.book("alice","STOP"));
        assertThrows(IllegalArgumentException.class,()->service.book("alice","OLD"));
        assertEquals("",Files.readString(root.resolve("enrollment.txt")));
        assertEquals(before,Files.readString(root.resolve("classes.txt")));
    }
    @Test public void canonicalIdsAndCapacityRemainConsistentAcrossBothCopies() throws Exception {
        service.book("alice","c1");service.book("bob","C1");
        String enrolled=Files.readString(root.resolve("enrollment.txt"));
        assertTrue(enrolled.contains("alice, C1, active"));
        assertThrows(IllegalArgumentException.class,()->service.book("charlie","C1"));
        assertThrows(IllegalArgumentException.class,()->service.book("alice","c1"));
        assertEquals(enrolled,Files.readString(root.resolve("enrollment.txt")));
        assertEquals(Files.readString(root.resolve("classes.txt")),Files.readString(mirror));
        assertTrue(Files.readAllLines(mirror).get(0).endsWith(", 2, 2, 20"));
    }
    @Test public void reschedulingAndCancellationRetainHistoryAndUpdateCounts() throws Exception {
        service.book("alice","C1");service.reschedule("alice","c1","c2");
        String enrolled=Files.readString(root.resolve("enrollment.txt"));
        assertTrue(enrolled.contains("alice, C1, cancelled"));
        assertTrue(enrolled.contains("alice, C2, active"));
        service.cancel("alice","c2");service.book("alice","C2");
        assertEquals(2,Files.readAllLines(root.resolve("enrollment.txt")).size());
        assertEquals(Files.readString(root.resolve("classes.txt")),Files.readString(mirror));
        assertTrue(Files.readAllLines(mirror).get(0).endsWith(", 2, 0, 20"));
        assertTrue(Files.readAllLines(mirror).get(1).endsWith(", 2, 1, 30"));
    }
    @Test public void failedMirrorWriteCannotCreateHalfAnEnrollment() throws Exception {
        String classes=Files.readString(root.resolve("classes.txt"));
        Files.delete(mirror);Files.createDirectory(mirror);
        assertThrows(java.io.IOException.class,()->service.book("alice","C1"));
        assertEquals("",Files.readString(root.resolve("enrollment.txt")));
        assertEquals(classes,Files.readString(root.resolve("classes.txt")));
    }
}

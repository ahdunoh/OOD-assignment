package ood.assignment;
import ood.assignment.classes.ClassFileStore;
import java.nio.file.*;
import java.util.*;
public class ClassFileStoreTest {
    @org.junit.Test public void regressionSuite() throws Exception { main(new String[0]); }
    static int checks;
    static void check(boolean b, String m) { if(!b)throw new AssertionError(m); checks++; }
    public static void main(String[] args) throws Exception {
        Path base=Files.createTempDirectory("class-sync-");
        try {
            Path root=Files.createDirectories(base.resolve("Project"));
            Path nested=Files.createDirectories(root.resolve("Project"));
            Files.writeString(root.resolve("build.xml"),"");
            Files.writeString(nested.resolve("build.xml"),"");
            Path a=root.resolve("classes.txt"), b=nested.resolve("classes.txt");
            Files.write(a,List.of("A, Primary", "B, New"));
            Files.write(b,List.of("A, Old", "C, Nested only"));
            var rows=ClassFileStore.read(a);
            check(rows.equals(List.of("A, Primary","B, New","C, Nested only")),"merge preserves unique and primary values");
            check(ClassFileStore.read(b).equals(rows),"both directories read same records");
            rows.add("D, Added");ClassFileStore.write(a,rows);
            check(Files.readAllLines(a).equals(rows),"outer add");
            check(Files.readAllLines(b).equals(rows),"inner add");
            rows.set(0,"A, Updated");ClassFileStore.write(b,rows);
            check(Files.readAllLines(a).equals(rows),"inner save updates outer");
            check(Files.readAllLines(b).equals(rows),"inner update");
            rows.set(1,"B, Cancelled");ClassFileStore.write(a,rows);
            check(Files.readAllLines(b).equals(rows),"status update synchronized");
            rows.remove(2);ClassFileStore.write(a,rows);
            check(Files.readAllLines(b).equals(rows),"removed record not resurrected");
            byte[] before=Files.readAllBytes(a);
            Files.delete(b);Files.createDirectory(b);
            try {ClassFileStore.write(a,List.of("BAD"));throw new AssertionError("accepted bad destination");}
            catch(java.io.IOException expected) {checks++;}
            check(Arrays.equals(before,Files.readAllBytes(a)),"failed mirror leaves primary intact");
            Files.delete(b);
            ClassFileStore.write(a,rows);
            check(Files.readAllLines(b).equals(rows),"missing mirror recreated");
            Path single=Files.createDirectory(base.resolve("Single")).resolve("classes.txt");
            ClassFileStore.write(single,List.of("S, Solo"));
            check(ClassFileStore.read(single).equals(List.of("S, Solo")),"standalone project supported");
            try(var files=Files.walk(base)) {check(files.noneMatch(p->p.toString().endsWith(".tmp")),"temporary files cleaned");}
        } finally {try(var files=Files.walk(base)){for(Path p:files.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);}}
        System.out.println("Passed "+checks+" class synchronization checks.");
    }
}

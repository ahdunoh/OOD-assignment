package ood.assignment.classes;

import java.io.IOException;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Student enrollment changes and their synchronized class counts. */
public final class EnrollmentService {
    private final Path classes;
    private final Path enrollments;
    public EnrollmentService() { this(Path.of(".")); }
    public EnrollmentService(Path directory) {
        classes = directory.resolve("classes.txt");
        enrollments = directory.resolve("enrollment.txt");
    }
    private List<String> enrollmentLines() throws IOException {
        return Files.exists(enrollments) ? new ArrayList<>(Files.readAllLines(enrollments)) : new ArrayList<>();
    }
    private static String[] fields(String line) { return line.split(", ", -1); }
    private static boolean active(String[] row, String username, String id) {
        return row.length >= 3 && row[0].equals(username) && row[1].equalsIgnoreCase(id)
                && row[2].equalsIgnoreCase("active");
    }
    private static int count(List<String> rows, String id) {
        Set<String> students = new HashSet<>();
        for (String line : rows) {
            String[] row = fields(line);
            if (row.length >= 3 && row[1].equalsIgnoreCase(id) && row[2].equalsIgnoreCase("active")) students.add(row[0]);
        }
        return students.size();
    }
    private static String[] course(List<String> rows, String id) {
        return rows.stream().map(EnrollmentService::fields)
                .filter(r -> r.length >= 7 && r[0].equalsIgnoreCase(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Class ID not found: " + id));
    }
    private static boolean cancelled(String[] row) { return row.length > 7 && row[7].equalsIgnoreCase("Cancelled"); }
    private static void beforeStart(String[] row) {
        try {
            ClassSchedule schedule = ClassSchedule.parse(row[3]);
            LocalTime start = LocalTime.parse(row[3].strip().split("\\s+")[1], DateTimeFormatter.ofPattern("H:mm"));
            if (!LocalDateTime.now(ZoneId.of("Asia/Kuala_Lumpur")).isBefore(schedule.date().atTime(start))) {
                throw new IllegalArgumentException("This class has already started. Enrollment changes are closed.");
            }
        } catch (java.time.format.DateTimeParseException ex) {
            throw new IllegalArgumentException("Ask the instructor to correct the class schedule.", ex);
        }
    }
    private static void available(String[] row, List<String> enrolled) {
        if (cancelled(row)) throw new IllegalArgumentException("This class has been cancelled.");
        beforeStart(row);
        int capacity = Integer.parseInt(row[4].strip().replaceFirst("\\s+students?$", ""));
        if (capacity < 1 || count(enrolled, row[0]) >= capacity) throw new IllegalArgumentException("Class is full or its capacity is invalid.");
    }
    private static void activate(List<String> lines, String student, String id) {
        // Reuse a cancelled record rather than creating duplicate username/class keys.
        for (int i=0;i<lines.size();i++) {
            String[] row=fields(lines.get(i));
            if (row.length>=3 && row[0].equals(student) && row[1].equalsIgnoreCase(id)) {
                row[1]=id;row[2]="active";
                if(row.length>=4)row[3]=LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur")).toString();
                else row=new String[]{student,id,"active",LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur")).toString()};
                lines.set(i,String.join(", ",row));return;
            }
        }
        lines.add(String.join(", ",student,id,"active",LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur")).toString()));
    }
    private static void deactivate(List<String> lines, String student, String id) {
        boolean found=false;
        for(int i=0;i<lines.size();i++) {
            String[] row=fields(lines.get(i));
            if(active(row,student,id)){row[2]="cancelled";lines.set(i,String.join(", ",row));found=true;}
        }
        if(!found)throw new IllegalArgumentException("You are not enrolled in class " + id + ".");
    }
    private void persist(List<String> classRows, List<String> enrollmentRows, Set<String> changed) throws IOException {
        List<String> originalClasses = ClassFileStore.read(classes);
        for(int i=0;i<classRows.size();i++) {
            String[] row=fields(classRows.get(i));
            if(row.length>=7 && changed.stream().anyMatch(id->id.equalsIgnoreCase(row[0]))) {
                int total=count(enrollmentRows,row[0]);
                row[5]=row[5].matches("\\d+\\s+students?")?total+" students":String.valueOf(total);
                classRows.set(i,String.join(", ",row));
            }
        }
        Path target=enrollments.toAbsolutePath();
        Path temp=Files.createTempFile(target.getParent(),"enrollment-",".tmp");
        try {
            Files.write(temp,enrollmentRows);
            ClassFileStore.write(classes,classRows);
            try {
                try {Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
                catch(AtomicMoveNotSupportedException ex){Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING);}
            } catch(IOException failure) {
                try {ClassFileStore.write(classes,originalClasses);}catch(IOException rollback){failure.addSuppressed(rollback);}
                throw failure;
            }
        } finally {Files.deleteIfExists(temp);}
    }
    public void book(String student, String id) throws IOException {
        synchronized(EnrollmentService.class) {
            List<String> rows=ClassFileStore.read(classes), enrolled=enrollmentLines();
            String[] row=course(rows,id);available(row,enrolled);
            if(enrolled.stream().map(EnrollmentService::fields).anyMatch(r->active(r,student,row[0])))
                throw new IllegalArgumentException("You are already enrolled in this class.");
            activate(enrolled,student,row[0]);persist(rows,enrolled,Set.of(row[0]));
        }
    }
    public void reschedule(String student, String oldId, String newId) throws IOException {
        synchronized(EnrollmentService.class) {
            if(oldId.equalsIgnoreCase(newId))throw new IllegalArgumentException("Choose a different class.");
            List<String> rows=ClassFileStore.read(classes), enrolled=enrollmentLines();
            String[] old=course(rows,oldId), next=course(rows,newId);
            if(!cancelled(old))beforeStart(old);
            available(next,enrolled);
            if(enrolled.stream().map(EnrollmentService::fields).anyMatch(r->active(r,student,next[0])))
                throw new IllegalArgumentException("You are already enrolled in the new class.");
            deactivate(enrolled,student,old[0]);activate(enrolled,student,next[0]);persist(rows,enrolled,Set.of(old[0],next[0]));
        }
    }
    public void cancel(String student, String id) throws IOException {
        synchronized(EnrollmentService.class) {
            List<String> rows=ClassFileStore.read(classes), enrolled=enrollmentLines();String[] row=course(rows,id);
            if(!cancelled(row))beforeStart(row);
            deactivate(enrolled,student,row[0]);persist(rows,enrolled,Set.of(row[0]));
        }
    }
}

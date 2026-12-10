package ood.assignment.classes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Shared dated schedule used by instructors and attendance officers. */
public record ClassSchedule(LocalDate date, LocalDateTime endsAt) {
    public static final String FORMAT = "YYYY-MM-DD HH:mm - HH:mm";
    private static final Pattern RANGE = Pattern.compile(
            "([0-9]{4}-[0-9]{2}-[0-9]{2})\\s+([0-9]{1,2}:[0-9]{2})\\s*-\\s*([0-9]{1,2}:[0-9]{2})");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("H:mm")
            .withResolverStyle(ResolverStyle.STRICT);

    public static ClassSchedule parse(String raw) {
        Matcher match = RANGE.matcher(raw.strip());
        if (!match.matches()) {
            throw new IllegalArgumentException("Use " + FORMAT
                    + " for the schedule, including the class end time.");
        }
        LocalDate date = LocalDate.parse(match.group(1));
        LocalTime start = LocalTime.parse(match.group(2), TIME);
        LocalTime end = LocalTime.parse(match.group(3), TIME);
        if (start.equals(end)) {
            throw new IllegalArgumentException("Class start and end times must be different.");
        }
        LocalDate endDate = end.isBefore(start) ? date.plusDays(1) : date;
        return new ClassSchedule(date, endDate.atTime(end));
    }
}

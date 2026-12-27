
import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Data {

    public static final int SLOTS_PER_DAY = 9;

    public enum Day {
        SUN, MON, TUE, WED, THU
    }

    public enum RoomType {
        HALL, LAB
    }

    public enum Specialty {
        AI, SE, NET
    }

    public record TimeWindow(Day day, int start, int end) {}

    public record Room(String id, RoomType type, String name,
                       List<TimeWindow> available) {}

    public record Teacher(String id, String name,
                          List<TimeWindow> available) {}

    public record Course(String id, int year, Specialty specialty,
                         String name, String lectureTeacherId,
                         int lectureHours, List<String> labTeacherIds,
                         int labHours) {

        public int labGroups() {
            return labTeacherIds.size();
        }
    }

    public static class DataException extends Exception {

        public DataException(String message) {
            super(message);
        }
    }

    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private final Map<String, Teacher> teachers = new LinkedHashMap<>();
    private final Map<String, Course> courses = new LinkedHashMap<>();

    private final Map<String, List<TimeWindow>> preferences =
            new LinkedHashMap<>();

    private Data() {
    }

    public Map<String, Room> rooms() {
        return Collections.unmodifiableMap(rooms);
    }

    public Map<String, Teacher> teachers() {
        return Collections.unmodifiableMap(teachers);
    }

    public Map<String, Course> courses() {
        return Collections.unmodifiableMap(courses);
    }

    public Map<String, List<TimeWindow>> preferences() {
        return Collections.unmodifiableMap(preferences);
    }

    public static Data load(Path file) throws DataException {

        List<String> lines;

        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);

        } catch (NoSuchFileException e) {
            throw new DataException("File not found: " + file.toAbsolutePath());

        } catch (MalformedInputException e) {
            throw new DataException("File is not UTF-8: " + file);

        } catch (IOException e) {
            throw new DataException(
                    "Cannot read file: " + file + " (" + e.getMessage() + ")");
        }

        Data data = new Data();

        Map<String, Integer> courseLines = new LinkedHashMap<>();
        Map<String, Integer> preferLines = new LinkedHashMap<>();

        for (int i = 0; i < lines.size(); i++) {

            String line = lines.get(i);
            line = line.replace("\uFEFF", "").strip();

            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            int number = i + 1;

            String[] fields = line.split("\\|", -1);

            for (int k = 0; k < fields.length; k++) {
                fields[k] = fields[k].strip();
            }

            try {

                String type = fields[0];

                switch (type) {

                    case "ROOM":
                        data.addRoom(fields);
                        break;

                    case "TEACHER":
                        data.addTeacher(fields);
                        break;

                    case "COURSE":
                        data.addCourse(fields);
                        courseLines.put(fields[1], number);
                        break;

                    case "PREFER":

                        requireFields(fields, 3);

                        if (!data.preferences.containsKey(fields[1])) {
                            data.preferences.put(
                                    fields[1], new ArrayList<TimeWindow>());
                        }

                        data.preferences.get(fields[1]).addAll(
                                parseWindows(fields[2]));

                        preferLines.put(fields[1], number);
                        break;

                    default:
                        throw new DataException(
                                "Unknown line type: " + type);
                }

            } catch (DataException e) {

                throw new DataException(
                        "Error at line " + number + ": " + e.getMessage());
            }
        }

        data.checkReferences(courseLines, preferLines);

        return data;
    }

    private void addRoom(String[] fields) throws DataException {

        requireFields(fields, 5);

        requireNew(rooms, fields[1], "room");

        RoomType type = parseEnum(
                RoomType.class, fields[2], "room type");

        List<TimeWindow> available = parseWindows(fields[4]);

        Room room = new Room(
                fields[1], type, fields[3], available);

        rooms.put(fields[1], room);
    }

    private void addTeacher(String[] fields) throws DataException {

        requireFields(fields, 4);

        requireNew(teachers, fields[1], "teacher");

        List<TimeWindow> available = parseWindows(fields[3]);

        Teacher teacher = new Teacher(
                fields[1], fields[2], available);

        teachers.put(fields[1], teacher);
    }

    private void addCourse(String[] fields) throws DataException {

        requireFields(fields, 10);

        requireNew(courses, fields[1], "course");

        int year = parseInt(fields[2], "Year");

        if (year != 4 && year != 5) {
            throw new DataException("Year must be 4 or 5");
        }

        Specialty specialty = parseEnum(
                Specialty.class, fields[3], "specialty");

        int lectureHours = parseDuration(
                fields[6], "Lecture duration");

        int groups = parseInt(
                fields[7], "Number of groups");

        if (groups < 1) {
            throw new DataException(
                    "Number of groups must be at least 1");
        }

        List<String> labTeachers = new ArrayList<>();

        String[] teacherIds = fields[8].split(",");

        for (String id : teacherIds) {
            labTeachers.add(id.strip());
        }

        if (labTeachers.size() == 1) {

            String teacherId = labTeachers.get(0);

            labTeachers = new ArrayList<>(
                    Collections.nCopies(groups, teacherId));

        } else if (labTeachers.size() != groups) {

            throw new DataException(
                    "Lab engineers must be 1 or one per group");
        }

        int labHours = parseDuration(
                fields[9], "Lab duration");

        Course course = new Course(
                fields[1],
                year,
                specialty,
                fields[4],
                fields[5],
                lectureHours,
                List.copyOf(labTeachers),
                labHours
        );

        courses.put(fields[1], course);
    }

    private void checkReferences(
            Map<String, Integer> courseLines,
            Map<String, Integer> preferLines) throws DataException {

        if (courses.isEmpty()) {
            throw new DataException("The file has no courses");
        }

        boolean hasHall = false;
        boolean hasLab = false;

        for (Room room : rooms.values()) {

            if (room.type() == RoomType.HALL) {
                hasHall = true;
            }

            if (room.type() == RoomType.LAB) {
                hasLab = true;
            }
        }

        if (!hasHall) {
            throw new DataException("The file has no HALL");
        }

        if (!hasLab) {
            throw new DataException("The file has no LAB");
        }

        for (Course course : courses.values()) {

            List<String> ids = new ArrayList<>(
                    course.labTeacherIds());

            ids.add(course.lectureTeacherId());

            for (String id : ids) {

                if (!teachers.containsKey(id)) {

                    throw new DataException(
                            "Error at line " + courseLines.get(course.id())
                                    + ": unknown teacher: " + id);
                }
            }
        }

        for (String id : preferences.keySet()) {

            if (!teachers.containsKey(id)) {

                throw new DataException(
                        "Error at line " + preferLines.get(id)
                                + ": preference for unknown teacher: " + id);
            }
        }
    }

    private static void requireFields(
            String[] fields, int count) throws DataException {

        if (fields.length != count) {

            throw new DataException(
                    fields[0] + " needs " + count
                            + " fields, found " + fields.length);
        }

        for (String value : fields) {

            if (value.isEmpty()) {
                throw new DataException(
                        "Empty field (missing information)");
            }
        }
    }

    private static void requireNew(
            Map<String, ?> map, String id, String what)
            throws DataException {

        if (map.containsKey(id)) {
            throw new DataException(
                    "Duplicate " + what + " id: " + id);
        }
    }

    private static int parseInt(
            String text, String what) throws DataException {

        try {
            return Integer.parseInt(text);

        } catch (NumberFormatException e) {

            throw new DataException(
                    what + " is not a number: " + text);
        }
    }

    private static int parseDuration(
            String text, String what) throws DataException {

        int hours = parseInt(text, what);

        if (hours != 2 && hours != 3) {
            throw new DataException(
                    what + " must be 2 or 3 hours");
        }

        return hours;
    }

    private static <E extends Enum<E>> E parseEnum(
            Class<E> type, String text, String what)
            throws DataException {

        E[] values = type.getEnumConstants();

        for (E value : values) {

            if (value.name().equals(text)) {
                return value;
            }
        }

        throw new DataException(
                what + " is unknown: " + text);
    }

    private static List<TimeWindow> parseWindows(
            String text) throws DataException {

        List<TimeWindow> windows = new ArrayList<>();

        String[] parts = text.split(";");

        for (String part : parts) {

            part = part.strip();

            if (part.isEmpty()) {
                continue;
            }

            String[] dayAndRange = part.split("\\s+");

            if (dayAndRange.length != 2) {
                throw new DataException(
                        "Badly written time: " + part);
            }

            Day day = parseEnum(
                    Day.class, dayAndRange[0], "Day");

            String[] range = dayAndRange[1].split("-");

            if (range.length != 2) {
                throw new DataException(
                        "Badly written time: " + part);
            }

            int start = parseSlot(range[0]);
            int end = parseSlot(range[1]);

            if (start >= end) {
                throw new DataException(
                        "Start must be before end: " + part);
            }

            windows.add(new TimeWindow(day, start, end));
        }

        if (windows.isEmpty()) {
            throw new DataException("No availability time");
        }

        return List.copyOf(windows);
    }

    private static int parseSlot(String time)
            throws DataException {

        if (time.matches("\\d{1,2}:30")) {

            int hour = Integer.parseInt(
                    time.substring(0, time.indexOf(':')));

            int slot = hour - 8;

            if (slot >= 0 && slot <= SLOTS_PER_DAY) {
                return slot;
            }
        }

        throw new DataException(
                "Time not allowed: " + time
                        + " (8:30 to 17:30, 24-hour clock)");
    }

    public static String timeOf(int slot) {
        return (8 + slot) + ":30";
    }
}

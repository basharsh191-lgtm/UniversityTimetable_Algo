import java.io.File;
import java.util.ArrayList;
import java.util.Scanner;

class Teacher {
    String name;
    boolean[][] available = new boolean[Data.DAYS][Data.SLOTS];
}

class Room {
    String name;
    boolean isLab;
    boolean[][] available = new boolean[Data.DAYS][Data.SLOTS];
}

class Course {
    String name;
    int year;
    String specialization;
}

class Session {
    int id;
    Course course;
    boolean isLab;
    int group;
    Teacher teacher;
    int duration;
}

class Placement {
    Session session;
    int day;
    int startSlot;
    Room room;

    Placement(Session session, int day, int startSlot, Room room) {
        this.session = session;
        this.day = day;
        this.startSlot = startSlot;
        this.room = room;
    }
}

public class Data {
    static final int DAYS = 5;
    static final int SLOTS = 9;
    static final String[] DAY_NAMES = {"SUN", "MON", "TUE", "WED", "THU"};

    ArrayList<Teacher> teachers = new ArrayList<Teacher>();
    ArrayList<Room> rooms = new ArrayList<Room>();
    ArrayList<Course> courses = new ArrayList<Course>();
    ArrayList<Session> sessions = new ArrayList<Session>();

    boolean load(String fileName) {
        teachers.clear();
        rooms.clear();
        courses.clear();
        sessions.clear();
        int lineNumber = 0;
        try (Scanner file = new Scanner(new File(fileName), "UTF-8")) {
            while (file.hasNextLine()) {
                String line = file.nextLine().trim();
                lineNumber++;
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                readLine(line);
            }
        } catch (Exception error) {
            System.out.println("Error in " + fileName + ", line " + lineNumber + ": " + error.getMessage());
            return false;
        }
        if (sessions.isEmpty() || !hasRoom(false) || !hasRoom(true)) {
            System.out.println("Error in " + fileName + ": need at least one COURSE, one HALL and one LAB");
            return false;
        }
        return true;
    }

    private void readLine(String line) throws Exception {
        String[] parts = line.split(",", -1);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
            check(!parts[i].isEmpty(), "empty field");
        }
        if (parts[0].equals("TEACHER")) {
            readTeacher(parts);
        } else if (parts[0].equals("ROOM")) {
            readRoom(parts);
        } else if (parts[0].equals("COURSE")) {
            readCourse(parts);
        } else {
            check(false, "unknown line type: " + parts[0]);
        }
    }

    private void readTeacher(String[] parts) throws Exception {
        check(parts.length == 3, "TEACHER needs: TEACHER,name,times");
        check(findTeacher(parts[1]) == null, "teacher written twice: " + parts[1]);
        Teacher teacher = new Teacher();
        teacher.name = parts[1];
        readTimes(parts[2], teacher.available);
        teachers.add(teacher);
    }

    private void readRoom(String[] parts) throws Exception {
        check(parts.length == 4, "ROOM needs: ROOM,name,HALL or LAB,times");
        check(parts[2].equals("HALL") || parts[2].equals("LAB"), "room type must be HALL or LAB");
        for (Room other : rooms) {
            check(!other.name.equals(parts[1]), "room written twice: " + parts[1]);
        }
        Room room = new Room();
        room.name = parts[1];
        room.isLab = parts[2].equals("LAB");
        readTimes(parts[3], room.available);
        rooms.add(room);
    }

    private void readCourse(String[] parts) throws Exception {
        check(parts.length == 8, "COURSE needs 8 fields");
        Course course = new Course();
        course.name = parts[1];
        course.year = readNumber(parts[2]);
        course.specialization = parts[3];
        check(course.year == 4 || course.year == 5, "year must be 4 or 5");
        check(parts[3].equals("AI") || parts[3].equals("SE") || parts[3].equals("NET"),
                "specialization must be AI, SE or NET");
        for (Course other : courses) {
            check(!(other.name.equals(course.name) && other.year == course.year
                    && other.specialization.equals(course.specialization)),
                    "course written twice: " + course.name);
        }
        courses.add(course);

        addSession(course, false, 0, parts[4], readNumber(parts[5]));

        String[] labTeachers = parts[6].split(";");
        int labHours = readNumber(parts[7]);
        for (int i = 0; i < labTeachers.length; i++) {
            addSession(course, true, i + 1, labTeachers[i].trim(), labHours);
        }
    }

    private void addSession(Course course, boolean isLab, int group, String teacherName, int duration)
            throws Exception {
        Session session = new Session();
        session.id = sessions.size();
        session.course = course;
        session.isLab = isLab;
        session.group = group;
        session.teacher = findTeacher(teacherName);
        session.duration = duration;
        check(session.teacher != null, "unknown teacher (write TEACHER lines first): " + teacherName);
        check(duration == 2 || duration == 3, "session hours must be 2 or 3");
        sessions.add(session);
    }

    private void readTimes(String text, boolean[][] available) throws Exception {
        for (String period : text.split(";")) {
            String[] dayAndHours = period.trim().split(" ");
            check(dayAndHours.length == 2, "write times like: SUN 8:30-12:30");
            int day = findDay(dayAndHours[0]);
            String[] hours = dayAndHours[1].split("-");
            check(hours.length == 2, "write times like: SUN 8:30-12:30");
            int start = timeToSlot(hours[0]);
            int end = timeToSlot(hours[1]);
            check(start < end, "end time must be after start time: " + period);
            for (int slot = start; slot < end; slot++) {
                available[day][slot] = true;
            }
        }
    }

    private int findDay(String dayName) throws Exception {
        for (int day = 0; day < DAYS; day++) {
            if (DAY_NAMES[day].equals(dayName)) {
                return day;
            }
        }
        throw new Exception("unknown day: " + dayName);
    }

    private int timeToSlot(String time) throws Exception {
        for (int slot = 0; slot <= SLOTS; slot++) {
            if (time.equals(slotToTime(slot))) {
                return slot;
            }
        }
        throw new Exception("bad time (use 8:30 up to 17:30): " + time);
    }

    static String slotToTime(int slot) {
        return (8 + slot) + ":30";
    }

    Teacher findTeacher(String name) {
        for (Teacher teacher : teachers) {
            if (teacher.name.equals(name)) {
                return teacher;
            }
        }
        return null;
    }

    private boolean hasRoom(boolean isLab) {
        for (Room room : rooms) {
            if (room.isLab == isLab) {
                return true;
            }
        }
        return false;
    }

    private int readNumber(String text) throws Exception {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException error) {
            throw new Exception("not a number: " + text);
        }
    }

    private void check(boolean condition, String message) throws Exception {
        if (!condition) {
            throw new Exception(message);
        }
    }
}

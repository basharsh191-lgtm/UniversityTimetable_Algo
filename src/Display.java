
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;

public class Display {

    public static class Row {
        int year;
        Data.Specialty specialty;
        Data.Day day;
        int start;
        int hours;
        String course;
        String teacher;
        String room;
        int group;

        public Row(int year, Data.Specialty specialty, Data.Day day,
                   int start, int hours, String course, String teacher,
                   String room, int group) {

            this.year = year;
            this.specialty = specialty;
            this.day = day;
            this.start = start;
            this.hours = hours;
            this.course = course;
            this.teacher = teacher;
            this.room = room;
            this.group = group;
        }
    }

    private static final String NO_SOLUTION =
            "No timetable satisfies all the constraints.";

    private static final String[] HEADERS = {
            "Day", "Time", "Course", "Teacher", "Room", "Group"
    };

    public static void print(Data data, List<Row> schedule) {

        if (schedule == null) {
            System.out.println(NO_SOLUTION);
            return;
        }

        TreeMap<String, List<Row>> result = sections(data, schedule);

        for (String title : result.keySet()) {

            System.out.println("\n=== " + title + " ===");

            List<Row> rows = result.get(title);

            if (rows.isEmpty()) {
                System.out.println("(no sessions)");
                continue;
            }

            List<String[]> table = new ArrayList<>();
            table.add(HEADERS);

            for (Row r : rows) {
                table.add(cells(r));
            }

            int[] width = new int[HEADERS.length];

            for (String[] line : table) {
                for (int i = 0; i < line.length; i++) {
                    if (line[i].length() > width[i]) {
                        width[i] = line[i].length();
                    }
                }
            }

            for (String[] line : table) {

                String output = "";

                for (int i = 0; i < line.length; i++) {
                    output += line[i];

                    for (int j = line[i].length(); j < width[i]; j++) {
                        output += " ";
                    }

                    output += " | ";
                }

                System.out.println(output);
            }
        }
    }

    public static void printData(Data data) {

        String previous = "";

        for (Data.Course c : data.courses().values()) {

            String section = title(c.year(), c.specialty());

            if (!section.equals(previous)) {
                System.out.println("\n=== " + section + " ===");
                previous = section;
            }

            System.out.println("* " + c.name());

            Data.Teacher teacher =
                    data.teachers().get(c.lectureTeacherId());

            System.out.println("    Lecture: " + c.lectureHours()
                    + " hours, " + teacher.name());

            for (int i = 0; i < c.labGroups(); i++) {

                String teacherId = c.labTeacherIds().get(i);

                Data.Teacher labTeacher =
                        data.teachers().get(teacherId);

                System.out.println("    Lab group " + (i + 1)
                        + ": " + c.labHours() + " hours, "
                        + labTeacher.name());
            }
        }

        System.out.println("\nRooms:");

        for (Data.Room r : data.rooms().values()) {
            System.out.println("* " + r.name() + " (" + r.type() + ")");
        }
    }

    public static void writeHtml(Data data, List<Row> schedule,
                                 Path file) throws IOException {

        StringBuilder html = new StringBuilder();

        html.append("<!DOCTYPE html>");
        html.append("<html lang=\"en\">");
        html.append("<head>");
        html.append("<meta charset=\"UTF-8\">");
        html.append("<title>Timetable</title>");

        html.append("<style>");
        html.append("body{font-family:Tahoma;margin:24px}");
        html.append("table{border-collapse:collapse;width:100%;margin-bottom:32px}");
        html.append("th,td{border:1px solid #999;padding:6px 10px;text-align:left}");
        html.append("th{background:#eee}");
        html.append("</style>");

        html.append("</head><body>");

        if (schedule == null) {

            html.append("<p>");
            html.append(NO_SOLUTION);
            html.append("</p>");

        } else {

            TreeMap<String, List<Row>> result = sections(data, schedule);

            for (String title : result.keySet()) {

                html.append("<h2>");
                html.append(escape(title));
                html.append("</h2>");

                html.append("<table><tr>");

                for (String header : HEADERS) {
                    html.append("<th>");
                    html.append(header);
                    html.append("</th>");
                }

                html.append("</tr>");

                List<Row> rows = result.get(title);

                for (Row r : rows) {

                    String[] values = cells(r);

                    html.append("<tr>");

                    for (String value : values) {
                        html.append("<td>");
                        html.append("<bdi>");
                        html.append(escape(value));
                        html.append("</bdi>");
                        html.append("</td>");
                    }

                    html.append("</tr>");
                }

                html.append("</table>");
            }
        }

        html.append("</body></html>");

        Files.writeString(file, html.toString(), StandardCharsets.UTF_8);
    }

    private static TreeMap<String, List<Row>> sections(
            Data data, List<Row> schedule) {

        TreeMap<String, List<Row>> result = new TreeMap<>();

        for (Data.Course c : data.courses().values()) {

            String section = title(c.year(), c.specialty());

            if (!result.containsKey(section)) {
                result.put(section, new ArrayList<Row>());
            }
        }

        for (Row r : schedule) {

            String section = title(r.year, r.specialty);

            if (!result.containsKey(section)) {
                result.put(section, new ArrayList<Row>());
            }

            result.get(section).add(r);
        }

        Comparator<Row> comparator =
                Comparator.comparing((Row r) -> r.day)
                        .thenComparingInt(r -> r.start)
                        .thenComparingInt(r -> r.group);

        for (List<Row> rows : result.values()) {
            rows.sort(comparator);
        }

        return result;
    }

    private static String title(int year, Data.Specialty specialty) {
        return "Year " + year + " - " + specialty;
    }

    private static String[] cells(Row r) {

        String groupName;

        if (r.group == 0) {
            groupName = "Lecture";
        } else {
            groupName = "G" + r.group;
        }

        return new String[] {
                r.day.name(),
                Data.timeOf(r.start) + "-"
                        + Data.timeOf(r.start + r.hours),
                r.course,
                r.teacher,
                r.room,
                groupName
        };
    }

    private static String escape(String text) {

        text = text.replace("&", "&amp;");
        text = text.replace("<", "&lt;");
        text = text.replace(">", "&gt;");

        return text;
    }

    public static List<Row> fakeSchedule() {

        Data.Specialty ai = Data.Specialty.AI;

        List<Row> rows = new ArrayList<>();

        rows.add(new Row(4, ai, Data.Day.SUN, 0, 2,
                "Course 1", "Dr. A", "Hall 1", 0));

        rows.add(new Row(4, ai, Data.Day.SUN, 2, 2,
                "Course 1", "Eng. C", "Lab 1", 1));

        rows.add(new Row(4, ai, Data.Day.MON, 0, 3,
                "Course 2", "Dr. B", "Hall 1", 0));

        rows.add(new Row(4, ai, Data.Day.TUE, 1, 2,
                "Course 2", "Eng. C", "Lab 1", 1));

        return rows;
    }
}

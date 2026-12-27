import java.io.FileOutputStream;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/** نقطة التشغيل. الدمج (State ثم Search) يضاف هنا لاحقاً. */
public class Main {
    public static void main(String[] args) {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true,
                StandardCharsets.UTF_8));
        Path file = Path.of(args.length > 0 ? args[0] : "data/small.txt");
        try {
            Data data = Data.load(file);
            System.out.println("Loaded: " + data.courses().size() + " courses, "
                    + data.teachers().size() + " teachers, " + data.rooms().size() + " rooms");

            if (args.length > 1 && args[1].equals("demo")) {
                // جدول وهمي لتجربة العرض فقط، لا علاقة له بالملف المقروء
                System.out.println("\n** DEMO: sample timetable, NOT built from your file **");
                Display.print(data, Display.fakeSchedule());
                Display.writeHtml(data, Display.fakeSchedule(), Path.of("schedule.html"));
                System.out.println("\nSaved: schedule.html");
            } else {
                Display.printData(data);
                System.out.println("\nTimetable: not generated yet (search is not implemented).");
            }
        } catch (Data.DataException e) {
            System.out.println(e.getMessage());
        } catch (IOException e) {
            System.out.println("Cannot save schedule.html: " + e.getMessage());
        }
    }
}


import java.io.FileOutputStream;
import java.io.FileDescriptor;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

public class Main {

    public static void main(String[] args) {

        System.setOut(new PrintStream(
                new FileOutputStream(FileDescriptor.out),
                true,
                StandardCharsets.UTF_8
        ));

        String fileName = args.length > 0
                ? args[0]
                : "small.txt";

        Data data = new Data();

        // Load input data
        if (!data.load(fileName)) {
            System.out.println("Failed to load data.");
            return;
        }

        // Display loaded information
        System.out.println("Data loaded successfully!");

        System.out.println("Courses: " + data.courses.size());
        System.out.println("Teachers: " + data.teachers.size());
        System.out.println("Rooms: " + data.rooms.size());
        System.out.println("Sessions: " + data.sessions.size());

        // Search is not implemented yet
        System.out.println("\nTimetable generation is not implemented yet.");
        
        // Test Display using a manually created schedule
        if (args.length > 1 && args[1].equals("demo")) {

            System.out.println("\n===== DEMO SCHEDULE =====");

            Display.main(new String[0]);
        }
    }
}

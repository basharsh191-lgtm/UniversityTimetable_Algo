import java.util.ArrayList;

public class Display {

    static void printSchedule(ArrayList<Placement> schedule) {
        if (schedule == null || schedule.isEmpty()) {
            System.out.println("No solution found.");
            return;
        }
        String[] specializations = {"AI", "SE", "NET"};
        for (int year = 4; year <= 5; year++) {
            for (String specialization : specializations) {
                printGroup(schedule, year, specialization);
            }
        }
    }

    private static void printGroup(ArrayList<Placement> schedule, int year, String specialization) {
        boolean titlePrinted = false;
        for (int day = 0; day < Data.DAYS; day++) {
            boolean dayPrinted = false;
            for (int slot = 0; slot < Data.SLOTS; slot++) {
                for (Placement placement : schedule) {
                    Course course = placement.session.course;
                    if (course.year != year || !course.specialization.equals(specialization)
                            || placement.day != day || placement.startSlot != slot) {
                        continue;
                    }
                    if (!titlePrinted) {
                        System.out.println();
                        System.out.println("===== Year " + year + " - " + specialization + " =====");
                        titlePrinted = true;
                    }
                    if (!dayPrinted) {
                        System.out.println(Data.DAY_NAMES[day]);
                        dayPrinted = true;
                    }
                    printPlacement(placement);
                }
            }
        }
    }

    private static void printPlacement(Placement placement) {
        Session session = placement.session;
        String time = Data.slotToTime(placement.startSlot) + "-"
                + Data.slotToTime(placement.startSlot + session.duration);
        String type = "Theory";
        if (session.isLab) {
            type = "Lab group " + session.group;
        }
        System.out.printf("  %-12s | %-18s | %-12s | %-10s | %s%n",
                time, session.course.name, type, session.teacher.name, placement.room.name);
    }

    // Demo only: a hand-made schedule for small.txt, so we can test printing before Search exists
    public static void main(String[] args) {
        Data data = new Data();
        if (!data.load("data/small.txt")) {
            return;
        }
        int[][] fake = {
            // session id, day, start slot, room index
            {0, 0, 0, 0},
            {1, 0, 2, 1},
            {2, 2, 2, 1},
            {3, 1, 0, 0},
            {4, 0, 4, 1},
            {5, 2, 0, 0},
            {6, 2, 4, 1}
        };
        ArrayList<Placement> schedule = new ArrayList<Placement>();
        for (int[] row : fake) {
            schedule.add(new Placement(data.sessions.get(row[0]), row[1], row[2], data.rooms.get(row[3])));
        }
        printSchedule(schedule);
    }
}

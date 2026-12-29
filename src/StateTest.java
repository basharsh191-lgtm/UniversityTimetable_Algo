// Tests State only. It does NOT check that the timetable obeys the constraints.
public class StateTest {

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new RuntimeException("FAILED: " + message);
        }
        System.out.println("OK: " + message);
    }

    public static void main(String[] args) {
        Data data = new Data();
        if (!data.load("data/small.txt")) {
            return;
        }

        State state = new State(data);
        check(state.getPlacedCount() == 0, "new state is empty");
        check(state.getUnplacedSessions().size() == 7, "7 sessions are waiting");
        check(!state.isComplete(), "empty state is not complete");

        Session first = data.sessions.get(0);
        Session second = data.sessions.get(1);
        state.add(new Placement(first, 0, 0, data.rooms.get(0)));
        state.add(new Placement(second, 0, 2, data.rooms.get(1)));
        check(state.getPlacedCount() == 2, "2 sessions added");
        check(state.isPlaced(first) && state.isPlaced(second), "both are marked as placed");
        check(state.getUnplacedSessions().size() == 5, "5 sessions are left");

        boolean rejected = false;
        try {
            state.add(new Placement(first, 1, 0, data.rooms.get(0)));
        } catch (IllegalStateException error) {
            rejected = true;
        }
        check(rejected && state.getPlacedCount() == 2, "same session cannot be added twice");

        State copy = state.copy();
        copy.add(new Placement(data.sessions.get(2), 2, 2, data.rooms.get(1)));
        check(copy.getPlacedCount() == 3 && state.getPlacedCount() == 2, "copy is independent");
        check(!state.isPlaced(data.sessions.get(2)), "original flags did not change");

        Placement removed = state.removeLast();
        check(removed.session == second, "removeLast returns the last one");
        check(state.getPlacedCount() == 1 && !state.isPlaced(second), "it is waiting again");
        check(copy.isPlaced(second), "removing from original does not touch the copy");

        int day = 0;
        for (Session session : state.getUnplacedSessions()) {
            int room = session.isLab ? 1 : 0;
            state.add(new Placement(session, day % Data.DAYS, 4, data.rooms.get(room)));
            day++;
        }
        check(state.isComplete() && state.getUnplacedSessions().isEmpty(), "all added: complete");

        Display.printSchedule(state.getSchedule());
    }
}

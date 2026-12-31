// DFS + Backtracking: builds a timetable one session at a time.
public class Search {

    private Data data;

    // counters for the performance report (reset on every solve)
    long tried = 0;   // candidate placements sent to Constraints
    long added = 0;   // placements accepted (= states generated)
    long removed = 0; // placements undone (backtracking)

    Search(Data data) {
        this.data = data;
    }

    // returns a complete valid timetable, or null if there is no solution
    State solve() {
        tried = 0;
        added = 0;
        removed = 0;
        State state = new State(data);
        if (dfs(state)) {
            return state;
        }
        return null;
    }

    // true  : state is now a complete timetable
    // false : it cannot be completed, and state is exactly as it was on entry
    boolean dfs(State state) {
        if (state.isComplete()) {
            return true;
        }
        Session session = state.getUnplacedSessions().get(0);

        for (int day = 0; day < Data.DAYS; day++) {
            for (int start = 0; start + session.duration <= Data.SLOTS; start++) {
                for (Room room : data.rooms) {
                    Placement candidate = new Placement(session, day, start, room);
                    if (tryPlacement(state, candidate)) {
                        return true;
                    }
                }
            }
        }
        return false; // every option failed: the caller must change its own choice
    }

    // add the candidate, search deeper, and undo it if that path fails
    private boolean tryPlacement(State state, Placement candidate) {
        tried++;
        if (!Constraints.canAdd(state, candidate)) {
            return false; // nothing was added, so nothing to undo
        }
        state.add(candidate);
        added++;
        if (dfs(state)) {
            return true;
        }
        state.removeLast();
        removed++;
        return false;
    }

    public static void main(String[] args) {
        String fileName = "small.txt";
        if (args.length > 0) {
            fileName = args[0];
        }
        Data data = new Data();
        if (!data.load(fileName)) {
            return;
        }
        Search search = new Search(data);
        long startTime = System.nanoTime();
        State result = search.solve();
        long millis = (System.nanoTime() - startTime) / 1000000;

        if (result == null) {
            Display.printSchedule(null);
        } else {
            Display.printSchedule(result.getSchedule());
        }
        System.out.println();
        System.out.println("Tried: " + search.tried + ", added: " + search.added
                + ", removed: " + search.removed + ", time: " + millis + " ms");
    }
}

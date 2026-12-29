import java.util.ArrayList;

// The timetable as it is right now. No constraint checking and no search here.
public class State {
    private Data data;                                                  // all the input (never changed here)
    private ArrayList<Placement> schedule = new ArrayList<Placement>(); // sessions already placed
    private boolean[] placed;                                           // placed[id] = is this session in the schedule?

    // a new state is an empty timetable
    State(Data data) {
        this.data = data;
        this.placed = new boolean[data.sessions.size()];
    }

    // the caller (Search) must check the constraints BEFORE calling add
    void add(Placement placement) {
        int id = placement.session.id;
        if (placed[id]) {
            throw new IllegalStateException("session " + id + " is already in the schedule");
        }
        schedule.add(placement);
        placed[id] = true;
    }

    // undo the last add (used for backtracking)
    Placement removeLast() {
        Placement last = schedule.remove(schedule.size() - 1);
        placed[last.session.id] = false;
        return last;
    }

    // a separate timetable: adding to the copy does not change this one
    State copy() {
        State other = new State(data);
        other.schedule.addAll(schedule);
        other.placed = placed.clone();
        return other;
    }

    // read only: use add / removeLast to change it
    ArrayList<Placement> getSchedule() {
        return schedule;
    }

    Data getData() {
        return data;
    }

    boolean isPlaced(Session session) {
        return placed[session.id];
    }

    ArrayList<Session> getUnplacedSessions() {
        ArrayList<Session> result = new ArrayList<Session>();
        for (Session session : data.sessions) {
            if (!placed[session.id]) {
                result.add(session);
            }
        }
        return result;
    }

    int getPlacedCount() {
        return schedule.size();
    }

    boolean isComplete() {
        return schedule.size() == data.sessions.size();
    }
}

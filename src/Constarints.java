
import java.util.ArrayList;

public class Constraints {

    // Main method: checks all six hard constraints
    public static boolean canAdd(State state, Placement candidate) {

        if (!isValidPlacement(candidate)) {
            return false;
        }

        if (!checkStudentConflict(state, candidate)) {
            return false;
        }

        if (!checkTeacherConflict(state, candidate)) {
            return false;
        }

        if (!checkRoomConflict(state, candidate)) {
            return false;
        }

        if (!checkRoomType(candidate)) {
            return false;
        }

        if (!checkTeacherAvailability(candidate)) {
            return false;
        }

        if (!checkRoomAvailability(candidate)) {
            return false;
        }

        return true;
    }

    // Checks that the candidate has valid time and data
    private static boolean isValidPlacement(Placement candidate) {

        if (candidate == null || candidate.session == null
                || candidate.room == null) {
            return false;
        }

        if (candidate.session.course == null
                || candidate.session.teacher == null) {
            return false;
        }

        if (candidate.day < 0 || candidate.day >= Data.DAYS) {
            return false;
        }

        if (candidate.startSlot < 0) {
            return false;
        }

        if (candidate.session.duration <= 0) {
            return false;
        }

        if (candidate.startSlot + candidate.session.duration
                > Data.SLOTS) {
            return false;
        }

        return true;
    }

    // Constraint 1: checks student conflicts
    public static boolean checkStudentConflict(
            State state, Placement candidate) {

        ArrayList<Placement> schedule = state.getSchedule();

        for (Placement existing : schedule) {

            if (existing.day != candidate.day) {
                continue;
            }

            if (!overlaps(existing, candidate)) {
                continue;
            }

            Course course1 = existing.session.course;
            Course course2 = candidate.session.course;

            boolean sameCohort =
                    course1.year == course2.year
                    && course1.specialization.equals(
                            course2.specialization);

            if (!sameCohort) {
                continue;
            }

            // Two theory sessions conflict
            if (!existing.session.isLab
                    && !candidate.session.isLab) {
                return false;
            }

            // Theory and lab sessions conflict
            if (existing.session.isLab
                    != candidate.session.isLab) {
                return false;
            }

            // Two lab sessions conflict only for the same group
            if (existing.session.isLab
                    && candidate.session.isLab
                    && existing.session.group
                    == candidate.session.group) {
                return false;
            }
        }

        return true;
    }

    // Constraint 2: checks teacher conflicts
    public static boolean checkTeacherConflict(
            State state, Placement candidate) {

        ArrayList<Placement> schedule = state.getSchedule();

        for (Placement existing : schedule) {

            if (existing.day != candidate.day) {
                continue;
            }

            if (existing.session.teacher.name.equals(
                    candidate.session.teacher.name)) {

                if (overlaps(existing, candidate)) {
                    return false;
                }
            }
        }

        return true;
    }

    // Constraint 3: checks room conflicts
    public static boolean checkRoomConflict(
            State state, Placement candidate) {

        ArrayList<Placement> schedule = state.getSchedule();

        for (Placement existing : schedule) {

            if (existing.day != candidate.day) {
                continue;
            }

            if (existing.room.name.equals(candidate.room.name)) {

                if (overlaps(existing, candidate)) {
                    return false;
                }
            }
        }

        return true;
    }

    // Constraint 4: checks room type
    public static boolean checkRoomType(Placement candidate) {

        return candidate.session.isLab == candidate.room.isLab;
    }

    // Constraint 5: checks teacher availability
    public static boolean checkTeacherAvailability(
            Placement candidate) {

        for (int slot = candidate.startSlot;
                slot < candidate.startSlot
                        + candidate.session.duration;
                slot++) {

            if (!candidate.session.teacher.available
                    [candidate.day][slot]) {
                return false;
            }
        }

        return true;
    }

    // Constraint 6: checks room availability
    public static boolean checkRoomAvailability(
            Placement candidate) {

        for (int slot = candidate.startSlot;
                slot < candidate.startSlot
                        + candidate.session.duration;
                slot++) {

            if (!candidate.room.available[candidate.day][slot]) {
                return false;
            }
        }

        return true;
    }

    // Checks whether two placements overlap in time
    private static boolean overlaps(
            Placement first, Placement second) {

        int firstStart = first.startSlot;
        int firstEnd = firstStart + first.session.duration;

        int secondStart = second.startSlot;
        int secondEnd = secondStart + second.session.duration;

        return firstStart < secondEnd
                && secondStart < firstEnd;
    }
}

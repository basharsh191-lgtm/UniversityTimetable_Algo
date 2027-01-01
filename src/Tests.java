// اختبارات المرحلة الأولى (DFS + Backtracking) - بدون أي مكتبة خارجية.
//
// التشغيل من مجلد المشروع:
//     javac -encoding UTF-8 -d out src/*.java
//     java -cp out Tests
//
// كل فحص يطبع PASS أو FAIL، ولا يتوقف البرنامج عند أول فشل حتى نرى كل النتائج.

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class Tests {

    static final long TIME_LIMIT_MS = 180000; // مهلة البحث الواحد (3 دقائق)

    static int passed = 0;
    static int failed = 0;
    static boolean timedOut = false;

    public static void main(String[] args) throws Exception {
        testData();
        testState();
        testConstraints();
        testSearch();
        testWholeProgram("data/small.txt");
        testWholeProgram("data/full.txt");
        measurePerformance();

        System.out.println();
        System.out.println("PASSED: " + passed + "   FAILED: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // =====================================================================
    // 1) البيانات: هل قُرئت؟ وهل الجلسات ممثلة كما يتوقع State و Search؟
    // =====================================================================
    static void testData() throws Exception {
        title("1. Data");
        Data data = new Data();
        check(data.load("data/small.txt"), "small.txt loads");
        check(data.teachers.size() == 4 && data.rooms.size() == 2 && data.courses.size() == 3,
                "small.txt: 4 teachers, 2 rooms, 3 courses");
        check(data.sessions.size() == 7, "small.txt: 7 sessions (3 theory + 4 lab)");

        // State يعتمد على أن id هو موقع الجلسة في القائمة
        boolean idsOk = true;
        boolean fieldsOk = true;
        for (int i = 0; i < data.sessions.size(); i++) {
            Session s = data.sessions.get(i);
            idsOk = idsOk && s.id == i;
            fieldsOk = fieldsOk && s.course != null && s.teacher != null
                    && (s.duration == 2 || s.duration == 3)
                    && (s.isLab ? s.group >= 1 : s.group == 0);
        }
        check(idsOk, "session.id equals its index in the list");
        check(fieldsOk, "every session has course, teacher, duration 2/3 and a correct group");

        // Dr_Basel متاح الأحد 8:30-12:30 أي الخانات 0..3 فقط
        Teacher basel = data.findTeacher("Dr_Basel");
        check(basel != null && basel.available[0][0] && basel.available[0][3] && !basel.available[0][4],
                "availability times are converted to the right slots");

        Data full = new Data();
        check(full.load("data/full.txt") && full.sessions.size() == 72, "full.txt: 72 sessions");

        System.out.println("  (the two error lines below are expected)");
        check(!new Data().load("data/no_such_file.txt"), "a missing file is rejected");

        File bad = File.createTempFile("bad", ".txt");
        bad.deleteOnExit();
        try (PrintWriter out = new PrintWriter(bad, "UTF-8")) {
            out.println("COURSE,X,4,AI,Nobody,2,Nobody,2");
        }
        check(!new Data().load(bad.getPath()), "a course with an unknown teacher is rejected");
    }

    // =====================================================================
    // 2) State: جدول فارغ ثم إضافة ثم تراجع. هذا ما يعتمد عليه Backtracking
    // =====================================================================
    static void testState() {
        title("2. State");
        Data data = new Data();
        Teacher t = teacher(data, "T");
        Room hall = room(data, "Hall", false);
        Session a = session(data, "A", 4, "AI", false, 0, t);
        Session b = session(data, "B", 4, "AI", false, 0, t);

        State state = new State(data);
        check(state.getPlacedCount() == 0 && !state.isComplete()
                && state.getUnplacedSessions().size() == 2, "a new state is empty");

        state.add(at(a, 0, 0, hall));
        check(state.getPlacedCount() == 1 && state.isPlaced(a)
                && state.getUnplacedSessions().size() == 1, "add changes the state");

        boolean rejected = false;
        try {
            state.add(at(a, 1, 0, hall));
        } catch (IllegalStateException error) {
            rejected = true;
        }
        check(rejected && state.getPlacedCount() == 1, "the same session cannot be added twice");

        State copy = state.copy();
        copy.add(at(b, 0, 2, hall));
        check(copy.isComplete() && !state.isPlaced(b), "copy is independent; all sessions = complete");

        state.removeLast();
        check(state.getPlacedCount() == 0 && !state.isPlaced(a), "removeLast restores the empty state");
    }

    // =====================================================================
    // 3) القيود الصلبة: كل قيد وحده، حالة مقبولة وحالة مرفوضة
    //    نستدعي دالة القيد نفسها، فإذا فشل الفحص نعرف أي قيد هو السبب
    // =====================================================================
    static void testConstraints() {
        title("3. Constraints");
        Data data = new Data();
        Teacher t1 = teacher(data, "T1");
        Teacher t2 = teacher(data, "T2");
        Room hall1 = room(data, "Hall1", false);
        Room hall2 = room(data, "Hall2", false);
        Room lab1 = room(data, "Lab1", true);
        Room lab2 = room(data, "Lab2", true);

        Session searchTheory = session(data, "Search", 4, "AI", false, 0, t1);
        Session logicTheory = session(data, "Logic", 4, "AI", false, 0, t2);
        Session searchLab1 = session(data, "Search", 4, "AI", true, 1, t2);
        Session searchLab2 = session(data, "Search", 4, "AI", true, 2, t1);
        Session logicLab1 = session(data, "Logic", 4, "AI", true, 1, t1);
        Session dbTheory = session(data, "Databases", 4, "SE", false, 0, t2);
        Session dbLab1 = session(data, "Databases", 4, "SE", true, 1, t2);
        Session year5Theory = session(data, "Robotics", 5, "AI", false, 0, t2);

        // نضع محاضرة Search النظرية: الأحد 8:30-10:30 في Hall1
        State theory = new State(data);
        theory.add(at(searchTheory, 0, 0, hall1));
        // نضع عملي Search فئة 1: الاثنين 8:30-10:30 في Lab1
        State lab = new State(data);
        lab.add(at(searchLab1, 1, 0, lab1));

        System.out.println(" Constraint 1: students");
        check(!Constraints.checkStudentConflict(theory, at(logicTheory, 0, 1, hall2)),
                "same cohort, overlapping theory -> rejected");
        check(!Constraints.checkStudentConflict(theory, at(searchLab2, 0, 0, lab1)),
                "theory and lab of the same cohort -> rejected");
        check(Constraints.checkStudentConflict(theory, at(logicTheory, 0, 2, hall2)),
                "consecutive sessions -> allowed");
        check(Constraints.checkStudentConflict(theory, at(logicTheory, 1, 0, hall2)),
                "another day -> allowed");
        check(Constraints.checkStudentConflict(theory, at(year5Theory, 0, 0, hall2)),
                "another year at the same time -> allowed");
        check(!Constraints.checkStudentConflict(lab, at(logicLab1, 1, 0, lab2)),
                "labs of the same group number -> rejected");
        check(Constraints.checkStudentConflict(lab, at(searchLab2, 1, 0, lab2)),
                "labs of different groups -> allowed");
        check(Constraints.checkStudentConflict(lab, at(dbLab1, 1, 0, lab2)),
                "labs of two specializations -> allowed");
        // قاعدة المعيدة: الدفعة هي السنة كلها، فالنظري يحضره كل طلاب السنة
        check(!Constraints.checkStudentConflict(theory, at(dbTheory, 0, 0, hall2)),
                "WHOLE YEAR: AI theory with SE theory -> rejected");
        check(!Constraints.checkStudentConflict(theory, at(dbLab1, 0, 0, lab1)),
                "WHOLE YEAR: AI theory with SE lab -> rejected");

        System.out.println(" Constraint 2: teacher");
        check(!Constraints.checkTeacherConflict(theory, at(searchLab2, 0, 1, lab1)),
                "same teacher, overlapping -> rejected");
        check(Constraints.checkTeacherConflict(theory, at(searchLab2, 0, 2, lab1)),
                "same teacher, consecutive -> allowed");
        check(Constraints.checkTeacherConflict(theory, at(logicTheory, 0, 0, hall2)),
                "different teachers, same time -> allowed");

        System.out.println(" Constraint 3: room");
        check(!Constraints.checkRoomConflict(theory, at(logicTheory, 0, 1, hall1)),
                "same room, overlapping -> rejected");
        check(Constraints.checkRoomConflict(theory, at(logicTheory, 0, 2, hall1)),
                "same room, consecutive -> allowed");
        check(Constraints.checkRoomConflict(theory, at(logicTheory, 0, 0, hall2)),
                "different rooms, same time -> allowed");

        System.out.println(" Constraint 4: room type");
        check(Constraints.checkRoomType(at(searchTheory, 0, 0, hall1)), "theory in hall -> allowed");
        check(!Constraints.checkRoomType(at(searchTheory, 0, 0, lab1)), "theory in lab -> rejected");
        check(Constraints.checkRoomType(at(searchLab1, 0, 0, lab1)), "lab in lab -> allowed");
        check(!Constraints.checkRoomType(at(searchLab1, 0, 0, hall1)), "lab in hall -> rejected");

        // متاح الأحد فقط من 8:30 حتى 12:30 (الخانات 0..3)
        System.out.println(" Constraint 5: teacher availability");
        Teacher partTime = teacher(data, "PartTime");
        onlySundayMorning(partTime.available);
        Session partSession = session(data, "P", 4, "AI", false, 0, partTime);
        check(Constraints.checkTeacherAvailability(at(partSession, 0, 2, hall1)),
                "10:30-12:30 is inside the available time -> allowed");
        check(!Constraints.checkTeacherAvailability(at(partSession, 0, 3, hall1)),
                "11:30-13:30 is partly outside -> rejected");
        check(!Constraints.checkTeacherAvailability(at(partSession, 1, 0, hall1)),
                "another day -> rejected");

        System.out.println(" Constraint 6: room availability");
        Room morningHall = room(data, "MorningHall", false);
        onlySundayMorning(morningHall.available);
        check(Constraints.checkRoomAvailability(at(searchTheory, 0, 2, morningHall)),
                "inside the room's time -> allowed");
        check(!Constraints.checkRoomAvailability(at(searchTheory, 0, 3, morningHall)),
                "partly outside -> rejected");
        check(!Constraints.checkRoomAvailability(at(searchTheory, 1, 0, morningHall)),
                "another day -> rejected");

        // canAdd هي التي يستدعيها Search: تجمع القيود وتحمي من القيم خارج الحدود
        System.out.println(" canAdd and time boundaries");
        State empty = new State(data);
        check(Constraints.canAdd(empty, at(searchTheory, 0, 0, hall1)), "a valid placement -> allowed");
        check(!Constraints.canAdd(empty, at(searchTheory, 0, 0, lab1)),
                "one violated constraint is enough to reject");
        check(Constraints.canAdd(empty, at(searchTheory, 0, 7, hall1)), "2 hours ending 17:30 -> allowed");
        check(!Constraints.canAdd(empty, at(searchTheory, 0, 8, hall1)), "ending after 17:30 -> rejected");
        check(!Constraints.canAdd(empty, at(searchTheory, -1, 0, hall1))
                && !Constraints.canAdd(empty, at(searchTheory, 5, 0, hall1))
                && !Constraints.canAdd(empty, at(searchTheory, 0, -1, hall1))
                && !Constraints.canAdd(empty, null), "bad day / slot / null -> rejected, no crash");
        check(empty.getPlacedCount() == 0, "canAdd does not change the state");
    }

    // =====================================================================
    // 4) البحث: بيانات صغيرة جدا نعرف جوابها مسبقا
    // =====================================================================
    static void testSearch() {
        title("4. Search (DFS + Backtracking)");

        // أ) حالة سهلة: أول خيار لكل جلسة يقود إلى الحل
        Data easy = new Data();
        room(easy, "Hall", false);
        room(easy, "Lab", true);
        session(easy, "A", 4, "AI", false, 0, teacher(easy, "T1"));
        session(easy, "A", 4, "AI", true, 1, teacher(easy, "T2"));
        Search search = new Search(easy);
        State first = search.solve();
        long firstTried = search.tried;
        check(first != null && first.isComplete(), "finds a complete timetable");
        check(search.tried > 0 && search.added == 2 && search.removed == 0,
                "tries placements and adds one per session");
        // الاستدعاء الثاني يعطي نفس العدادات، أي أنه بدأ من جدول فارغ من جديد
        State second = search.solve();
        check(second != null && second != first && second.getPlacedCount() == 2
                && search.tried == firstTried, "every solve starts from a new empty state");
        check(search.dfs(second) && search.tried == firstTried,
                "stops at once when the state is already complete");

        // ب) حالة تجبر على التراجع:
        //    أستاذ النظري متاح 8:30-12:30، وأستاذ العملي 8:30-10:30 فقط.
        //    البحث يضع النظري أولا الساعة 8:30 فلا يبقى مكان للعملي، فيتراجع،
        //    ثم يجرب 9:30 فيتراجع أيضا، ثم ينجح عند 10:30.
        Data trap = new Data();
        room(trap, "Hall", false);
        room(trap, "Lab", true);
        Teacher theoryTeacher = teacher(trap, "T1");
        onlySundayMorning(theoryTeacher.available);
        Teacher labTeacher = teacher(trap, "T2");
        onlySundayMorning(labTeacher.available);
        labTeacher.available[0][2] = false;
        labTeacher.available[0][3] = false;
        session(trap, "A", 4, "AI", false, 0, theoryTeacher);
        session(trap, "A", 4, "AI", true, 1, labTeacher);
        Search backtracking = new Search(trap);
        State solved = backtracking.solve();
        check(backtracking.removed == 2, "backtracks exactly twice");
        check(solved != null && solved.getSchedule().get(0).startSlot == 2
                && solved.getSchedule().get(1).startSlot == 0, "then finds the expected solution");

        // ج) حالة مستحيلة
        Data impossible = impossibleData(1);
        Search noWay = new Search(impossible);
        check(noWay.solve() == null, "impossible data -> null");
        State state = new State(impossible);
        check(!noWay.dfs(state) && state.getPlacedCount() == 0,
                "after failing, the state is empty again (everything was undone)");
    }

    // =====================================================================
    // 5) البرنامج كاملا: Data -> Search -> State/Constraints -> Display
    //    لا نكتفي بقول Search إنه انتهى، بل نتحقق من الجدول بأنفسنا
    // =====================================================================
    static void testWholeProgram(String fileName) throws Exception {
        title("5. Whole program: " + fileName);
        Data data = new Data();
        if (!data.load(fileName)) {
            check(false, "load " + fileName);
            return;
        }
        Search search = new Search(data);
        State result = solveWithLimit(search);
        if (result == null) {
            check(false, timedOut ? "TIME LIMIT reached - result unknown" : "a solution was found");
            return;
        }
        ArrayList<Placement> schedule = result.getSchedule();

        // كل جلسة مرة واحدة بالضبط
        int[] count = new int[data.sessions.size()];
        for (Placement p : schedule) {
            count[p.session.id]++;
        }
        boolean eachOnce = schedule.size() == data.sessions.size();
        for (int c : count) {
            eachOnce = eachOnce && c == 1;
        }
        check(eachOnce, "complete: all " + data.sessions.size() + " sessions, each exactly once");

        // نعيد بناء الجدول من الصفر ونسأل Constraints عن كل إضافة (لا نكرر منطقه هنا)
        State replay = new State(data);
        int rejected = 0;
        for (Placement p : schedule) {
            if (!Constraints.canAdd(replay, p)) {
                rejected++;
            }
            replay.add(p);
        }
        check(rejected == 0, "every placement passes Constraints.canAdd");

        // قاعدة السنة كلها نفحصها هنا بشكل مستقل، لأن replay لا يكتشف خطأ داخل Constraints نفسه
        int conflicts = wholeYearConflicts(schedule);
        check(conflicts == 0, "no theory session overlaps another session of the same year"
                + " (conflicting pairs: " + conflicts + ")");

        check(displayMatches(schedule), "Display shows exactly the final state");
        Display.printSchedule(schedule);
    }

    static int wholeYearConflicts(ArrayList<Placement> schedule) {
        int conflicts = 0;
        for (int i = 0; i < schedule.size(); i++) {
            for (int j = i + 1; j < schedule.size(); j++) {
                Placement a = schedule.get(i);
                Placement b = schedule.get(j);
                boolean sameTime = a.day == b.day
                        && a.startSlot < b.startSlot + b.session.duration
                        && b.startSlot < a.startSlot + a.session.duration;
                boolean sharedStudents = a.session.course.year == b.session.course.year
                        && (!a.session.isLab || !b.session.isLab);
                if (sameTime && sharedStudents) {
                    conflicts++;
                }
            }
        }
        return conflicts;
    }

    // نلتقط ما يطبعه Display ونقارنه سطرا بسطر مع محتوى State
    static boolean displayMatches(ArrayList<Placement> schedule) throws Exception {
        PrintStream screen = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, "UTF-8"));
        try {
            Display.printSchedule(schedule);
        } finally {
            System.setOut(screen);
        }

        ArrayList<String> shown = new ArrayList<String>();
        String group = "";
        String day = "";
        for (String line : buffer.toString("UTF-8").split("\\R")) {
            if (line.startsWith("=====")) {
                group = line;
            } else if (line.contains("|")) {
                String row = group + "/" + day;
                for (String part : line.split("\\|")) {
                    row += "/" + part.trim();
                }
                shown.add(row);
            } else if (!line.isEmpty()) {
                day = line;
            }
        }

        ArrayList<String> expected = new ArrayList<String>();
        for (Placement p : schedule) {
            Session s = p.session;
            expected.add("===== Year " + s.course.year + " - " + s.course.specialization + " ====="
                    + "/" + Data.DAY_NAMES[p.day]
                    + "/" + Data.slotToTime(p.startSlot) + "-" + Data.slotToTime(p.startSlot + s.duration)
                    + "/" + s.course.name
                    + "/" + (s.isLab ? "Lab group " + s.group : "Theory")
                    + "/" + s.teacher.name
                    + "/" + p.room.name);
        }
        Collections.sort(shown);
        Collections.sort(expected);
        return shown.equals(expected);
    }

    // =====================================================================
    // قياس الأداء: الزمن وعدد المحاولات والإضافات والتراجعات
    // =====================================================================
    static void measurePerformance() throws Exception {
        title("Performance (numbers depend on the data and the computer)");
        for (String fileName : new String[] {"data/small.txt", "data/full.txt"}) {
            Data data = new Data();
            if (data.load(fileName)) {
                measure(fileName, data, 5);
            }
        }
        // حالات مستحيلة متزايدة الحجم: تظهر كيف ينمو عمل البحث
        for (int freeCourses = 0; freeCourses <= 2; freeCourses++) {
            measure("impossible, " + freeCourses + " free course(s) first", impossibleData(freeCourses), 1);
        }
    }

    static void measure(String name, Data data, int runs) throws Exception {
        if (timedOut) {
            System.out.println("  " + name + ": skipped (an earlier search is still running)");
            return;
        }
        Search search = new Search(data);
        String times = "";
        State result = null;
        for (int i = 0; i < runs; i++) {
            long start = System.currentTimeMillis();
            result = solveWithLimit(search);
            long millis = System.currentTimeMillis() - start;
            if (timedOut) {
                System.out.println("  " + name + ": TIME LIMIT reached - result unknown");
                return;
            }
            times += millis + " ";
            if (millis > 5000) {
                break; // بحث طويل: مرة واحدة تكفي
            }
        }
        System.out.println("  " + name + " (" + data.sessions.size() + " sessions): "
                + (result == null ? "no solution" : "solved"));
        System.out.println("      tried=" + search.tried + "  added=" + search.added
                + "  removed=" + search.removed + "  visited states=" + (search.added + 1)
                + "  time(ms) per run: " + times.trim());
    }

    // =====================================================================
    // دوال مساعدة
    // =====================================================================
    static State solveWithLimit(Search search) throws Exception {
        FutureTask<State> task = new FutureTask<State>(search::solve);
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
        try {
            return task.get(TIME_LIMIT_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException error) {
            timedOut = true;
            return null;
        }
    }

    // مقررات حرة ثم مقرر أستاذه متاح ساعة واحدة بينما جلسته ساعتان
    static Data impossibleData(int freeCourses) {
        Data data = new Data();
        room(data, "Hall", false);
        room(data, "Lab", true);
        for (int i = 0; i < freeCourses; i++) {
            session(data, "Free" + i, 4, "AI", false, 0, teacher(data, "T" + i));
            session(data, "Free" + i, 4, "AI", true, 1, teacher(data, "L" + i));
        }
        Teacher busy = teacher(data, "Busy");
        onlySundayMorning(busy.available);
        busy.available[0][1] = false;
        busy.available[0][2] = false;
        busy.available[0][3] = false;
        session(data, "Last", 4, "AI", false, 0, busy);
        return data;
    }

    static Teacher teacher(Data data, String name) {
        Teacher t = new Teacher();
        t.name = name;
        allWeek(t.available);
        data.teachers.add(t);
        return t;
    }

    static Room room(Data data, String name, boolean isLab) {
        Room r = new Room();
        r.name = name;
        r.isLab = isLab;
        allWeek(r.available);
        data.rooms.add(r);
        return r;
    }

    // جلسة مدتها ساعتان
    static Session session(Data data, String courseName, int year, String specialization,
            boolean isLab, int group, Teacher teacher) {
        Course course = new Course();
        course.name = courseName;
        course.year = year;
        course.specialization = specialization;
        data.courses.add(course);

        Session s = new Session();
        s.id = data.sessions.size();
        s.course = course;
        s.isLab = isLab;
        s.group = group;
        s.teacher = teacher;
        s.duration = 2;
        data.sessions.add(s);
        return s;
    }

    static Placement at(Session session, int day, int startSlot, Room room) {
        return new Placement(session, day, startSlot, room);
    }

    static void allWeek(boolean[][] available) {
        for (int day = 0; day < Data.DAYS; day++) {
            for (int slot = 0; slot < Data.SLOTS; slot++) {
                available[day][slot] = true;
            }
        }
    }

    static void onlySundayMorning(boolean[][] available) {
        for (int day = 0; day < Data.DAYS; day++) {
            for (int slot = 0; slot < Data.SLOTS; slot++) {
                available[day][slot] = day == 0 && slot <= 3;
            }
        }
    }

    static void title(String text) {
        System.out.println();
        System.out.println("=== " + text + " ===");
    }

    static void check(boolean condition, String name) {
        if (condition) {
            passed++;
            System.out.println("  PASS  " + name);
        } else {
            failed++;
            System.out.println("  FAIL  " + name);
        }
    }
}

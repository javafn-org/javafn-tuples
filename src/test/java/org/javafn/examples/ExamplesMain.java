package org.javafn.examples;

import org.javafn.tuples.DoublePair;
import org.javafn.tuples.Index;
import org.javafn.tuples.IntPair;
import org.javafn.tuples.LongObjPair;
import org.javafn.tuples.ObjIntPair;
import org.javafn.tuples.Pair;
import org.javafn.tuples.Pairs;
import org.javafn.tuples.Quad;
import org.javafn.tuples.Quads;
import org.javafn.tuples.Trio;
import org.javafn.tuples.Trios;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

public class ExamplesMain {

    public record Student(String name, String major, double gpa) {
        public Student withMajor(final String _major) {
            return new Student(name, _major, gpa);
        }
    }
    public record Course(String code, int credits, double minGpa) {}
    public record Room(String building, String number, int capacity) {}
    public record SeatAssignment(String courseCode, String roomLabel, String advisor) {}
    public enum Term { SPRING_2026, FALL_2026 }
    public enum Standing { HONORS, GOOD, PROBATION }

    public record Point(double x, double y) {}
    public record ConfigKey(String name, boolean flag) {}
    public enum ResponseFormat { COMPACT, VERBOSE }

    private static void auditAccess(final UUID studentId, final String name) {}

    private static Standing evaluateStanding(final UUID studentId, final Student student) {
        if (student.gpa() >= 3.5) return Standing.HONORS;
        return student.gpa() >= 2.0 ? Standing.GOOD : Standing.PROBATION;
    }

    private static Room assignRoom(final Course course, final Term term) {
        return new Room("Gauss Hall", "204", 30);
    }

    private static String lookupAdvisor(final Student student, final Course course) {
        return "Dr. Noether";
    }

    private static void logAssignment(final UUID id, final Student student, final Course course, final Room room) {}
    private static void logWaitlistPosition(final int position, final Student student) {}

    private static Optional<String> lookupOverride(final ConfigKey key) {
        return Optional.of("value-for-" + key.name());
    }

    private static String renderXmlParam(final String name, final String value) {
        return "<param name=\"%s\" value=\"%s\"/>".formatted(name, value);
    }

    public static void main(final String[] args) {
        pairBasics();
        pairStreamPipeline();
        pairMapInterop();
        trioAndQuadPipeline();
        primitiveAndMixedTuples();
        indexEnumeration();
        sequenceOperations();
    }

    public static void pairBasics() {
        final UUID studentId = UUID.randomUUID();
        final Set<UUID> activeIds = Set.of(studentId);
        final Map<UUID, Student> roster = new HashMap<>();

        //********************************************************************************
        // snips-start: tuple_pair_basics
        final Pair<UUID, Student> entry = Pair.of(studentId, new Student("Ada Lovelace", "Mathematics", 3.95));

        // Record accessors
        final UUID    id      = entry.v1();
        final Student student = entry.v2();

        // Immutable "withers" return a new Pair (and can change a slot's type)
        final Pair<UUID, Student>   changedMajor = entry.v2(student.withMajor("Computer Science"));
        final Pair<String, Student> byRegistrar  = entry.v1("REG-2026-0042");

        // Predicates over all slots or a single slot
        final boolean onDeansList = entry.matches((uid, s) -> activeIds.contains(uid) && s.gpa() >= 3.5);
        final boolean isActive    = entry.matches1(activeIds::contains);
        final boolean honorsGpa   = entry.matches2(s -> s.gpa() >= 3.5);

        // Side effects: peek returns this; consume returns void
        entry.peek((uid, s) -> auditAccess(uid, s.name()))
             .peek1(uid -> System.out.println("Student ID: " + uid))
             .peek2(s -> System.out.println("Name: " + s.name()))
             .consume(roster::put);

        // Mapping: collapse all slots, or transform one slot (with or without seeing the other)
        final String label = entry.map((uid, s) -> s.name() + " (" + uid + ")");
        final Pair<String, Student> shortId = entry.map1(uid -> uid.toString().substring(0, 8));
        final Pair<UUID, String> directoryLine = entry.map2((uid, s) ->
                "%s [%s] — %s".formatted(s.name(), s.major(), uid.toString().substring(0, 8)));

        // Promote to a Trio with a value or a BiFunction
        final Trio<UUID, Student, Term>     enrolled  = entry.toTrio(Term.FALL_2026);
        final Trio<UUID, Student, Standing> evaluated = entry.toTrio((uid, s) -> evaluateStanding(uid, s));
        // snips-end: tuple_pair_basics
    }

    public static void pairStreamPipeline() {
        final List<ConfigKey> keys = List.of(
                new ConfigKey("host", false),
                new ConfigKey("debug", true));

        //********************************************************************************
        // snips-start: tuple_pair_pipeline
        // Carry a config key alongside its optional override through a stream pipeline
        final List<String> xmlParams = keys.stream()
                .map(key -> Pair.of(key, lookupOverride(key)))
                .filter(Pairs.matches2(Optional::isPresent))
                .map(Pairs.map2(Optional::get))
                .map(Pairs.map((key, val) -> renderXmlParam(key.name(), val)))
                .toList();

        // Two-argument map2 lets you compute the new v2 while still referencing v1
        final Map<String, String> resolved = keys.stream()
                .map(key -> Pair.of(key, lookupOverride(key).orElse("default")))
                .map(Pairs.map2((key, val) -> key.flag() ? "true" : val))
                .map(Pairs.map1(ConfigKey::name))
                .collect(Pair.toMap());
        // snips-end: tuple_pair_pipeline
    }

    public static void pairMapInterop() {
        final Map<UUID, Student> roster = Map.of(
                UUID.randomUUID(), new Student("Ada Lovelace", "Mathematics", 3.95),
                UUID.randomUUID(), new Student("Alan Turing", "Computer Science", 3.80),
                UUID.randomUUID(), new Student("Grace Hopper", "Mathematics", 3.40));
        final List<Pair<UUID, Student>> transfers = List.of(
                Pair.of(UUID.randomUUID(), new Student("Katherine Johnson", "Mathematics", 4.00)));
        final Map<UUID, Student> activeRoster = new HashMap<>(roster);

        //********************************************************************************
        // snips-start: tuple_pair_map_interop
        // Convert Map entries into Pairs so filters/transforms use named parameters, then collect back
        final Map<UUID, Standing> honorsStanding = roster.entrySet().stream()
                .map(Pair::from)
                .filter(Pairs.matches2(s -> s.gpa() >= 3.5))
                .map(Pairs.map2((id, student) -> evaluateStanding(id, student)))
                .collect(Pair.toMap());

        // Or consume Pairs directly into an existing Map or sink
        transfers.forEach(Pairs.consume(activeRoster::put));
        // snips-end: tuple_pair_map_interop
    }

    public static void trioAndQuadPipeline() {
        final Map<UUID, Student> roster = Map.of(
                UUID.randomUUID(), new Student("Ada Lovelace", "Mathematics", 3.95),
                UUID.randomUUID(), new Student("Alan Turing", "Computer Science", 3.80),
                UUID.randomUUID(), new Student("Grace Hopper", "Mathematics", 3.40));
        final Course seminar = new Course("CS-410", 3, 3.5);
        final Term term = Term.FALL_2026;

        //********************************************************************************
        // snips-start: tuple_trio_quad_pipeline
        // Grow a Pair -> Trio -> Quad as each pipeline stage attaches context, then collapse back to a Pair
        final Map<UUID, SeatAssignment> seats = roster.entrySet().stream()
                .map(Pair::from)
                .map(Pairs.toTrio(seminar))                                                    // (id, student, course)
                .filter(Trios.matches((id, student, course) -> student.gpa() >= course.minGpa()))
                .map(Trios.toQuad((id, student, course) -> assignRoom(course, term)))          // (id, student, course, room)
                .filter(Quads.matches4(room -> room.capacity() > 0))
                .peek(Quads.peek((id, student, course, room) -> logAssignment(id, student, course, room)))
                .map(Quads.map4(room -> room.building() + " " + room.number()))                // swap Room -> String label
                .map(Quads.map((id, student, course, roomLabel) ->
                        Pair.of(id, new SeatAssignment(course.code(), roomLabel, lookupAdvisor(student, course)))))
                .collect(Pair.toMap());
        // snips-end: tuple_trio_quad_pipeline
    }

    public static void primitiveAndMixedTuples() {
        final Course seminar = new Course("CS-410", 3, 3.5);
        final List<Pair<Course, Student>> enrollments = List.of(
                Pair.of(seminar, new Student("Ada Lovelace", "Mathematics", 3.95)),
                Pair.of(new Course("MATH-220", 4, 2.5), new Student("Alan Turing", "Computer Science", 3.80)));

        //********************************************************************************
        // snips-start: tuple_primitives
        // Pure primitive tuple: IntPair (unboxed int, int) for a credit-hour range
        final IntPair creditLimits = IntPair.of(12, 18);
        final int slack            = creditLimits.map((min, max) -> max - min);   // 6
        final IntPair partTime     = creditLimits.map1(min -> min - 6);           // IntPair(6, 18)

        // Mixed primitive + object tuples: LongObjPair and ObjIntPair
        // Companion methods encode the first two slot types as I/L/D/O (here LO = long, Object)
        final List<String> formattedUptimes = Stream.of(
                        LongObjPair.of(86_400L, ResponseFormat.COMPACT),
                        LongObjPair.of(86_400L, ResponseFormat.VERBOSE))
                .map(Pairs.mapLO((uptimeSec, format) -> switch (format) {
                    case COMPACT -> Long.toString(uptimeSec);
                    case VERBOSE -> "{\"uptime\": " + uptimeSec + "}";
                }))
                .toList();

        // Return a compound (Object, int) result without boxing the seat count
        final ObjIntPair<Course> enrollmentCount = ObjIntPair.of(seminar, 24);
        final boolean hasStudents = enrollmentCount.matches2(enrolled -> enrolled > 0);

        // Transition between object and primitive specializations mid-pipeline
        final double totalQualityPoints = enrollments.stream()
                .map(Pairs.map1ToInt(Course::credits))         // Pair<Course, Student> -> Index<Student> (int, Object)
                .map(Pairs.mapIO2ToDouble(Student::gpa))       // Index<Student>        -> IntDoublePair (int, double)
                .mapToDouble(p -> p.map((credits, gpa) -> credits * gpa))
                .sum();
        // snips-end: tuple_primitives
    }

    public static void indexEnumeration() {
        final List<Student> waitlist = List.of(
                new Student("Ada Lovelace", "Mathematics", 3.95),
                new Student("Alan Turing", "Computer Science", 3.80),
                new Student("Grace Hopper", "Mathematics", 3.40),
                new Student("Katherine Johnson", "Mathematics", 4.00));
        final int openSeats = 2;

        //********************************************************************************
        // snips-start: tuple_index
        // Inline: enumerate elements mid-pipeline with Index.each() (or Pairs.index())
        // Index<V2> is the (int, Object) pair, with i() as a readable alias for v1()
        final List<Index<Student>> remaining = waitlist.stream()
                .map(Index.each())
                .filter(entry -> entry.i() >= openSeats)
                .toList();

        // Wrapper: enumerate an entire stream with Index.over(stream) (or Pairs.index(stream))
        // Companion helpers for Index use the IO (int, Object) suffix
        Index.over(waitlist.stream())
                .peek(Pairs.peekIO((pos, student) -> logWaitlistPosition(pos, student)))
                .map(Pairs.mapIO2((pos, student) -> "#%d %s".formatted(pos + 1, student.name())))
                .forEach(Pairs.consumeIO((pos, line) -> System.out.println(line)));

        // Index.eachAs(fn) maps the running counter directly into a Pair<R, A>
        final Map<String, Student> bySeatNumber = waitlist.stream()
                .map(Index.eachAs(i -> "SEAT-" + (i + 1)))     // Stream<Pair<String, Student>>
                .collect(Pair.toMap());
        // snips-end: tuple_index
    }

    public static void sequenceOperations() {
        final double canvasWidth = 800.0;
        final double canvasHeight = 600.0;
        final double[] canvasCoords = {
                0.10, 0.20,
                0.50, 0.85,
                0.90, 0.30
        };
        final double[] incompleteCoords = { 0.10, 0.20, 0.50 };
        final String[] vertices = { "A", "B", "C", "D" };

        //********************************************************************************
        // snips-start: tuple_sequences
        // chunks: turn flat normalized canvas coordinates [x0, y0, x1, y1, ...] into DoublePairs
        final List<Point> points = Pairs.chunks(canvasCoords)            // throws if length is odd
                .map(Pairs.mapDD((x, y) -> new Point(x * canvasWidth, y * canvasHeight)))
                .toList();

        // Provide a pad value when the array length may not be a multiple of the tuple arity
        final List<DoublePair> padded = Pairs.chunks(incompleteCoords, 0.0).toList(); // last pair: (0.5, 0.0)

        // windows: overlapping sliding windows of adjacent elements (n - 1 pairs; empty if length < 2)
        final List<String> edges = Pairs.windows(vertices)
                .map(Pairs.map((from, to) -> from + " -> " + to))         // "A -> B", "B -> C", "C -> D"
                .toList();

        // zip: pair two streams elementwise, stopping at the shorter stream (primitive streams stay unboxed)
        final List<String> zipped = Pairs.zip(IntStream.range(0, 3), LongStream.of(10L, 20L, 30L, 40L))
                .map(Pairs.mapIL((i, ts) -> i + "@" + ts))
                .toList();

        // partition: eagerly split a stream into Pair<trueStream, falseStream>
        final Pair<IntStream, IntStream> split = Pairs.partition(IntStream.range(0, 10), n -> n % 2 == 0);
        final int[] evens = split.v1().toArray();
        final int[] odds  = split.v2().toArray();

        // stream: flatten a homogeneous tuple back into a stream of its elements
        final int[] flattened = Stream.of(IntPair.of(1, 2), IntPair.of(3, 4))
                .flatMapToInt(Pairs::stream)
                .toArray();                                              // [1, 2, 3, 4]
        // snips-end: tuple_sequences
    }
}

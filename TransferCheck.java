import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

public class TransferCheck {
    record Leg(int ordinal, String route, String from, String to, int departure, int arrival) {}
    record Link(String from, String to) {}
    static final Pattern TIME = Pattern.compile("D([0-9]{1,3})@([01][0-9]|2[0-3]):([0-5][0-9])");
    static final Pattern ID = Pattern.compile("[A-Za-z0-9_.-]{1,64}");
    static String id(String s) {
        if (!ID.matcher(s).matches()) throw new IllegalArgumentException("invalid identifier: " + s);
        return s;
    }
    static int number(String s, int min, int max) {
        if (!s.matches("[0-9]{1,6}")) throw new IllegalArgumentException("invalid number: " + s);
        int n = Integer.parseInt(s);
        if (n < min || n > max) throw new IllegalArgumentException("number outside " + min + ".." + max + ": " + s);
        return n;
    }
    static int time(String s) {
        var m = TIME.matcher(s);
        if (!m.matches()) throw new IllegalArgumentException("expected D0@HH:mm, D1@HH:mm, etc.: " + s);
        return Integer.parseInt(m.group(1))*1440 + Integer.parseInt(m.group(2))*60 + Integer.parseInt(m.group(3));
    }
    @FunctionalInterface interface Row { void accept(String[] cells); }
    static void read(Path file, String header, int width, Row row) throws IOException {
        try (var reader = Files.newBufferedReader(file)) {
            if (!header.equals(reader.readLine())) throw new IllegalArgumentException(file + ":1: expected TSV header " + header);
            String line;
            int n = 1;
            while ((line = reader.readLine()) != null) {
                n++;
                if (line.isBlank()) continue;
                try {
                    var cells = line.split("\t", -1);
                    if (cells.length != width) throw new IllegalArgumentException("expected " + width + " columns");
                    row.accept(cells);
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException(file + ":" + n + ": " + e.getMessage());
                }
            }
        }
    }
    static int run(String[] args) throws IOException {
        if (args.length != 3) throw new IllegalArgumentException("usage: java TransferCheck.java LEGS.tsv WALKS.tsv MIN_BUFFER");
        int buffer = number(args[2], 0, 1440);
        Map<Link,Integer> walks = new HashMap<>();
        read(Path.of(args[1]), "from\tto\tminutes", 3, c -> {
            var key = new Link(id(c[0]), id(c[1]));
            if (key.from().equals(key.to())) throw new IllegalArgumentException("same-stop walking is implicitly zero");
            if (walks.putIfAbsent(key, number(c[2], 0, 1440)) != null) throw new IllegalArgumentException("duplicate directed walk");
        });
        Map<String, TreeMap<Integer, Leg>> trips = new TreeMap<>();
        read(Path.of(args[0]), "trip\tleg\troute\tfrom\tto\tdepart\tarrive", 7, c -> {
            var trip = id(c[0]);
            var leg = new Leg(number(c[1], 1, 999999), id(c[2]), id(c[3]), id(c[4]), time(c[5]), time(c[6]));
            if (leg.arrival() < leg.departure()) throw new IllegalArgumentException("arrival precedes departure; set the next-day marker explicitly");
            if (trips.computeIfAbsent(trip, k -> new TreeMap<>()).putIfAbsent(leg.ordinal(), leg) != null)
                throw new IllegalArgumentException("duplicate leg number for " + trip);
        });
        if (trips.isEmpty()) throw new IllegalArgumentException("no scheduled legs");
        for (var e : trips.entrySet()) {
            int want = 0;
            for (int actual : e.getValue().keySet()) if (++want != actual)
                throw new IllegalArgumentException(e.getKey() + ": leg numbers must be contiguous from 1");
        }
        System.out.println("trip\tfrom_leg\tto_leg\tfrom_route\tto_route\tgap_min\twalk_min\tbuffer_min\tslack_min\tstatus");
        int failures = 0;
        for (var e : trips.entrySet()) {
            Leg prev = null;
            for (Leg next : e.getValue().values()) {
                if (prev != null) {
                    int gap = next.departure() - prev.arrival();
                    Integer walk = prev.to().equals(next.from()) ? Integer.valueOf(0) : walks.get(new Link(prev.to(), next.from()));
                    Integer slack = walk == null ? null : gap - walk - buffer;
                    String status = walk == null ? "NO_WALK" : slack < 0 ? "MISSED" : "OK";
                    if (!status.equals("OK")) failures++;
                    System.out.printf("%s\t%d\t%d\t%s\t%s\t%d\t%s\t%d\t%s\t%s%n", e.getKey(), prev.ordinal(), next.ordinal(),
                        prev.route(), next.route(), gap, walk == null ? "" : walk.toString(), buffer,
                        slack == null ? "" : slack.toString(), status);
                }
                prev = next;
            }
        }
        return failures == 0 ? 0 : 1;
    }
    public static void main(String[] args) {
        try { System.exit(run(args)); }
        catch (IOException | IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(2);
        }
    }
}

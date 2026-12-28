import java.nio.file.*;
import java.sql.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.Arrays;
import java.util.Objects;

class StatisticsJdbcCheck {
    static record Scenario(long elder, String metric, String start, String end, int count, String avg, int alerts) {}
    public static void main(String[] args) throws Exception {
        var sql = Files.readString(Path.of("sql/statistics.sql"));
        var queries = Arrays.stream(sql.replaceAll("(?m)^--.*$", "").split(";"))
            .map(String::strip).filter(statement -> statement.startsWith("SELECT"))
            .map(statement -> statement.replace("@metric_code", "?").replace("@elder_id", "?")
                .replace("@start_at", "?").replace("@end_at", "?")).toList();
        if (queries.size() != 2) throw new AssertionError("expected two statistics queries");
        try (var conn = DriverManager.getConnection(
                requiredEnv("ELDERPULSE_TEST_JDBC_URL"), requiredEnv("ELDERPULSE_TEST_DB_USER"),
                Objects.requireNonNullElse(System.getenv("ELDERPULSE_TEST_DB_PASSWORD"), ""))) {
            conn.setReadOnly(true);
            conn.setAutoCommit(false);
            try (var trend = conn.prepareStatement(queries.get(0));
                 var summary = conn.prepareStatement(queries.get(1))) {
                for (var s : new Scenario[] {
                    new Scenario(3,"SYS_BP","2026-12-20T00:00:00+08:00","2026-12-26T00:00:00+08:00",6,"126.83",2),
                    new Scenario(3,"SYS_BP","2026-12-22T16:00:00Z","2026-12-24T16:00:00Z",2,"113.00",2),
                    new Scenario(3,"SYS_BP","2026-12-26T00:00:00+08:00","2026-12-27T00:00:00+08:00",0,null,0),
                    new Scenario(4,"SYS_BP","2026-12-20T00:00:00+08:00","2026-12-26T00:00:00+08:00",2,"144.00",1)
                }) {
                    bind(trend, s);
                    bind(summary, s);
                    int points = 0;
                    try (var rs = trend.executeQuery()) {
                        while (rs.next()) {
                            if (!rs.getString("unit").equals("mmHg")) throw new AssertionError(s);
                            points++;
                        }
                    }
                    try (var rs = summary.executeQuery()) {
                        if (!rs.next()) throw new AssertionError(s);
                        var avg = rs.getBigDecimal("average_value");
                        if (points != s.count || rs.getInt("record_count") != s.count
                                || rs.getInt("abnormal_count") != s.alerts
                                || (s.avg == null ? avg != null : avg == null || avg.compareTo(new BigDecimal(s.avg)) != 0))
                            throw new AssertionError(s);
                        System.out.printf("PASS elder=%d, points=%d, average=%s, alerts=%d%n", s.elder, points, avg, s.alerts);
                    }
                }
            } finally { conn.rollback(); }
        }
    }
    private static void bind(PreparedStatement sql, Scenario s) throws SQLException {
        sql.setString(1, s.metric);
        sql.setLong(2, s.elder);
        sql.setObject(3, local(s.start));
        sql.setObject(4, local(s.end));
    }
    private static String requiredEnv(String key) {
        var value = System.getenv(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException(key + " is required");
        return value;
    }


    private static LocalDateTime local(String value) {
        return OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.of("Asia/Shanghai")).toLocalDateTime();
    }
}



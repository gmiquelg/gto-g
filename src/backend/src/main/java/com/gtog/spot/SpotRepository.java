package com.gtog.spot;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads formats and spots. They are reference data written only by Flyway migrations, so there is nothing to save
 * here and no JPA entity to keep in step with the schema.
 */
@Repository
public class SpotRepository {

    /** A game format; {@code available} is false while it has no spots yet. */
    public record Format(
            long id,
            String code,
            String gameType,
            int tableSize,
            BigDecimal stackBb,
            BigDecimal anteBb,
            String source,
            boolean available) {}

    /** One choice of a spot; {@code sizeBb} is the total put in after it, null for fold and check. */
    public record StoredAction(ActionKind kind, BigDecimal sizeBb) {}

    /** A spot with its choices and its strategy: 169 rows in hand-ID order, one value per choice, in tenths of a %. */
    public record StoredSpot(
            long id,
            String path,
            String actor,
            BigDecimal potBb,
            BigDecimal toCallBb,
            Double reach,
            List<StoredAction> actions,
            int[][] strategy) {}

    private static final String FORMAT_COLUMNS = """
            SELECT f.id, f.code, f.game_type, f.table_size, f.stack_bb, f.ante_bb, f.source,
                   EXISTS (SELECT 1 FROM spots s WHERE s.format_id = f.id) AS available
            FROM formats f""";

    private static final String SPOT_COLUMNS = """
            SELECT s.id, s.path, p.name AS actor, s.pot_bb, s.to_call_bb, s.reach, s.strategy
            FROM spots s JOIN positions p ON p.id = s.actor_position_id""";

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;
    private final JsonMapper jsonMapper;

    public SpotRepository(JdbcTemplate jdbc, JsonMapper jsonMapper) {
        this.jdbc = jdbc;
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);
        this.jsonMapper = jsonMapper;
    }

    public List<Format> findFormats() {
        return jdbc.query(FORMAT_COLUMNS + " ORDER BY f.sort_order", (rs, row) -> format(rs));
    }

    public Optional<Format> findFormat(String code) {
        return jdbc.query(FORMAT_COLUMNS + " WHERE f.code = ?", (rs, row) -> format(rs), code).stream()
                .findFirst();
    }

    /** Position names of a table size, in action order. */
    public List<String> findPositionNames(int tableSize) {
        return jdbc.queryForList(
                "SELECT name FROM positions WHERE table_size = ? ORDER BY sort_order", String.class, tableSize);
    }

    public Optional<StoredSpot> findSpot(long formatId, String path) {
        List<StoredSpot> spots = withActions(jdbc.query(
                SPOT_COLUMNS + " WHERE s.format_id = ? AND s.path = ?", (rs, row) -> spot(rs), formatId, path));
        return spots.stream().findFirst();
    }

    /** Every spot of a format, for the data checks. */
    public List<StoredSpot> findSpots(long formatId) {
        return withActions(
                jdbc.query(SPOT_COLUMNS + " WHERE s.format_id = ? ORDER BY s.id", (rs, row) -> spot(rs), formatId));
    }

    /** Which of {@code paths} have a spot in the format. */
    public Set<String> findExistingPaths(long formatId, Collection<String> paths) {
        if (paths.isEmpty()) {
            return Set.of();
        }
        MapSqlParameterSource parameters =
                new MapSqlParameterSource().addValue("formatId", formatId).addValue("paths", paths);
        return new HashSet<>(namedJdbc.queryForList(
                "SELECT path FROM spots WHERE format_id = :formatId AND path IN (:paths)", parameters, String.class));
    }

    private List<StoredSpot> withActions(List<StoredSpot> spots) {
        if (spots.isEmpty()) {
            return spots;
        }
        Map<Long, List<StoredAction>> actions = new HashMap<>();
        namedJdbc.query(
                "SELECT spot_id, kind, size_bb FROM spot_actions WHERE spot_id IN (:ids) ORDER BY spot_id, action_order",
                new MapSqlParameterSource(
                        "ids", spots.stream().map(StoredSpot::id).toList()),
                rs -> {
                    actions.computeIfAbsent(rs.getLong("spot_id"), id -> new ArrayList<>())
                            .add(new StoredAction(
                                    ActionKind.fromValue(rs.getString("kind")), rs.getBigDecimal("size_bb")));
                });
        return spots.stream()
                .map(spot -> new StoredSpot(
                        spot.id(),
                        spot.path(),
                        spot.actor(),
                        spot.potBb(),
                        spot.toCallBb(),
                        spot.reach(),
                        List.copyOf(actions.getOrDefault(spot.id(), List.of())),
                        spot.strategy()))
                .toList();
    }

    private static Format format(ResultSet rs) throws SQLException {
        return new Format(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getString("game_type"),
                rs.getInt("table_size"),
                rs.getBigDecimal("stack_bb"),
                rs.getBigDecimal("ante_bb"),
                rs.getString("source"),
                rs.getBoolean("available"));
    }

    private StoredSpot spot(ResultSet rs) throws SQLException {
        double reach = rs.getDouble("reach");
        return new StoredSpot(
                rs.getLong("id"),
                rs.getString("path"),
                rs.getString("actor"),
                rs.getBigDecimal("pot_bb"),
                rs.getBigDecimal("to_call_bb"),
                rs.wasNull() ? null : reach,
                List.of(),
                jsonMapper.readValue(rs.getString("strategy"), int[][].class));
    }
}

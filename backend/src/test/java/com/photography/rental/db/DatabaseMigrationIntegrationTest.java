package com.photography.rental.db;

import com.photography.rental.mapper.CategoryMapper;
import com.photography.rental.mapper.EquipmentMapper;
import com.photography.rental.mapper.MaintenanceRecordMapper;
import com.photography.rental.mapper.MakeupArtistMapper;
import com.photography.rental.mapper.OrderItemMapper;
import com.photography.rental.mapper.OrderMapper;
import com.photography.rental.mapper.PhotographerMapper;
import com.photography.rental.mapper.ScheduleMapper;
import com.photography.rental.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

@EnabledIfEnvironmentVariable(named = "PHASE2_DB_TEST", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class DatabaseMigrationIntegrationTest {

    private static final List<String> REQUIRED_TABLES = List.of(
            "user",
            "category",
            "equipment",
            "equipment_image",
            "order",
            "order_item",
            "schedule",
            "photographer",
            "makeup_artist",
            "maintenance_record",
            "sys_config"
    );

    private static final Pattern MYSQL_DATABASE_PATTERN =
            Pattern.compile("^jdbc:mysql://[^/]+/([^?;/]+)");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private EquipmentMapper equipmentMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderItemMapper orderItemMapper;

    @Autowired
    private ScheduleMapper scheduleMapper;

    @Autowired
    private PhotographerMapper photographerMapper;

    @Autowired
    private MakeupArtistMapper makeupArtistMapper;

    @Autowired
    private MaintenanceRecordMapper maintenanceRecordMapper;

    @DynamicPropertySource
    static void isolatedDatabaseProperties(DynamicPropertyRegistry registry) {
        String url = requireEnvironment("PHASE2_TEST_DB_URL");
        Matcher matcher = MYSQL_DATABASE_PATTERN.matcher(url);
        if (!matcher.find()) {
            throw new IllegalStateException("PHASE2_TEST_DB_URL must be a MySQL JDBC URL");
        }
        String databaseName = matcher.group(1);
        if (!databaseName.startsWith("photography_rental_phase2_test_")
                && !databaseName.startsWith("photography_rental_phase2_ci_")) {
            throw new IllegalStateException(
                    "Refusing to run database integration tests outside an isolated Phase 2 schema: "
                            + databaseName
            );
        }

        String username = environmentOrDefault("PHASE2_TEST_DB_USERNAME", "root");
        String password = environmentOrDefault("PHASE2_TEST_DB_PASSWORD", "123456");
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> username);
        registry.add("spring.datasource.password", () -> password);
        registry.add("spring.flyway.enabled", () -> "false");
        registry.add("spring.task.scheduling.enabled", () -> "false");
        registry.add("app.order.status-refresh-interval", () -> "86400000");
        registry.add("app.jwt.secret", () -> "phase2-database-test-secret-at-least-32-bytes");
    }

    @Test
    void allRequiredTablesExist() {
        List<String> actualTables = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE()",
                String.class
        );

        assertThat(actualTables).containsAll(REQUIRED_TABLES);
        assertThat(actualTables).contains("flyway_schema_history");
    }

    @Test
    void migrationHistoryRunsInExpectedOrder() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history "
                        + "WHERE success = 1 AND version IS NOT NULL ORDER BY installed_rank",
                String.class
        );

        assertThat(versions).containsExactly("1", "2", "3");
    }

    @Test
    void keyColumnsAndIndexesMatchResourceModel() {
        Map<String, Map<String, Object>> columns = jdbcTemplate.query(
                "SELECT table_name, column_name, column_type, is_nullable, column_default "
                        + "FROM information_schema.columns "
                        + "WHERE table_schema = DATABASE()",
                rs -> {
                    Map<String, Map<String, Object>> result = new java.util.LinkedHashMap<>();
                    while (rs.next()) {
                        String key = rs.getString("table_name") + "." + rs.getString("column_name");
                        result.put(key, Map.of(
                                "type", rs.getString("column_type").toLowerCase(),
                                "nullable", rs.getString("is_nullable"),
                                "default", String.valueOf(rs.getString("column_default"))
                        ));
                    }
                    return result;
                }
        );

        assertThat(columns.get("equipment.images")).containsEntry("type", "json");
        assertThat(columns.get("order_item.resource_type"))
                .containsEntry("type", "varchar(32)")
                .containsEntry("nullable", "NO");
        assertThat(columns.get("order_item.resource_id"))
                .containsEntry("type", "bigint")
                .containsEntry("nullable", "NO");
        assertThat(columns.get("schedule.resource_type"))
                .containsEntry("type", "varchar(32)")
                .containsEntry("nullable", "NO");
        assertThat(columns.get("schedule.quantity"))
                .containsEntry("type", "int")
                .containsEntry("nullable", "NO")
                .containsEntry("default", "1");
        assertThat(columns.get("equipment.available_stock"))
                .containsEntry("type", "int")
                .containsEntry("nullable", "NO");
        assertThat(columns.get("photographer.deleted"))
                .containsEntry("type", "tinyint")
                .containsEntry("nullable", "NO")
                .containsEntry("default", "0");
        assertThat(columns.get("makeup_artist.deleted"))
                .containsEntry("type", "tinyint")
                .containsEntry("nullable", "NO")
                .containsEntry("default", "0");

        assertThat(indexColumns("idx_order_item_resource"))
                .containsExactly("resource_type", "resource_id");
        assertThat(indexColumns("idx_schedule_resource_period"))
                .containsExactly("resource_type", "resource_id", "status", "start_time", "end_time");
        assertThat(indexColumns("idx_equipment_time"))
                .containsExactly("equipment_id", "start_time", "end_time");
    }

    @Test
    void mapperQueriesExecuteAgainstInitializedSchema() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 10, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 10, 18, 0);

        assertThat(userMapper.selectList(null)).isEmpty();
        assertThat(categoryMapper.selectList(null)).isEmpty();
        assertThat(equipmentMapper.selectList(null)).isEmpty();
        assertThat(orderMapper.selectList(null)).isEmpty();
        assertThat(orderItemMapper.selectList(null)).isEmpty();
        assertThat(scheduleMapper.selectList(null)).isEmpty();
        assertThat(photographerMapper.selectList(null)).isEmpty();
        assertThat(makeupArtistMapper.selectList(null)).isEmpty();
        assertThat(maintenanceRecordMapper.selectList(null)).isEmpty();

        assertThat(scheduleMapper.sumEquipmentOccupiedQuantity(1L, start, end)).isZero();
        assertThat(scheduleMapper.countPersonnelConflicts("PHOTOGRAPHER", 1L, start, end)).isZero();
        assertThatCode(() -> orderMapper.selectRevenueTrend(7)).doesNotThrowAnyException();
        assertThatCode(() -> orderMapper.selectStatusDistribution()).doesNotThrowAnyException();
        assertThatCode(() -> orderItemMapper.selectHotEquipment(5)).doesNotThrowAnyException();
    }

    private List<String> indexColumns(String indexName) {
        return jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.statistics "
                        + "WHERE table_schema = DATABASE() AND index_name = ? "
                        + "ORDER BY table_name, seq_in_index",
                String.class,
                indexName
        );
    }

    private static String requireEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " must be set for Phase 2 database tests");
        }
        return value;
    }

    private static String environmentOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}

package com.photography.rental.db;

import com.photography.rental.common.ResourceType;
import com.photography.rental.dto.OrderRequest;
import com.photography.rental.entity.Equipment;
import com.photography.rental.entity.User;
import com.photography.rental.mapper.EquipmentMapper;
import com.photography.rental.mapper.UserMapper;
import com.photography.rental.service.OrderService;
import com.photography.rental.service.ScheduleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@EnabledIfEnvironmentVariable(named = "PHASE4_DB_TEST", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class Phase4OrderRollbackIntegrationTest {

    private static final Pattern MYSQL_DATABASE_PATTERN =
            Pattern.compile("^jdbc:mysql://[^/]+/([^?;/]+)");
    private static final LocalDateTime START = LocalDateTime.of(2030, 2, 1, 9, 0);
    private static final LocalDateTime END = LocalDateTime.of(2030, 2, 1, 18, 0);

    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private UserMapper userMapper;
    @Autowired private EquipmentMapper equipmentMapper;
    @Autowired private OrderService orderService;

    @SpyBean
    private ScheduleService scheduleService;

    @MockBean
    private Clock businessClock;

    @DynamicPropertySource
    static void isolatedDatabaseProperties(DynamicPropertyRegistry registry) {
        String url = requireEnvironment("PHASE4_TEST_DB_URL");
        Matcher matcher = MYSQL_DATABASE_PATTERN.matcher(url);
        if (!matcher.find()) {
            throw new IllegalStateException("PHASE4_TEST_DB_URL must be a MySQL JDBC URL");
        }
        String databaseName = matcher.group(1);
        if (!databaseName.startsWith("photography_rental_phase4_test_")
                && !databaseName.startsWith("photography_rental_phase4_ci_")) {
            throw new IllegalStateException(
                    "Refusing to run Phase 4 database tests outside an isolated Phase 4 schema: "
                            + databaseName
            );
        }

        String username = environmentOrDefault("PHASE4_TEST_DB_USERNAME", "root");
        String password = environmentOrDefault("PHASE4_TEST_DB_PASSWORD", "123456");
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> username);
        registry.add("spring.datasource.password", () -> password);
        registry.add("spring.flyway.enabled", () -> "false");
        registry.add("spring.task.scheduling.enabled", () -> "false");
        registry.add("mybatis-plus.configuration.log-impl",
                () -> "org.apache.ibatis.logging.nologging.NoLoggingImpl");
        registry.add("app.order.status-refresh-interval", () -> "86400000");
        registry.add("app.jwt.secret", () -> "phase4-database-test-secret-at-least-32-bytes");
    }

    @BeforeEach
    void setUp() {
        when(businessClock.getZone()).thenReturn(ZoneId.of("Asia/Shanghai"));
        when(businessClock.instant()).thenReturn(
                LocalDateTime.of(2030, 1, 1, 8, 0)
                        .atZone(ZoneId.of("Asia/Shanghai")).toInstant());
        cleanIsolatedSchema();
    }

    @Test
    void failureAfterFirstScheduleRollsBackOrderItemsAndSchedules() {
        Equipment first = equipment("Rollback Camera A");
        Equipment second = equipment("Rollback Camera B");
        User owner = user();

        AtomicInteger calls = new AtomicInteger();
        doAnswer(invocation -> {
            if (calls.incrementAndGet() == 2) {
                throw new IllegalStateException("injected schedule failure");
            }
            return invocation.callRealMethod();
        }).when(scheduleService).createSchedule(
                any(ResourceType.class),
                anyLong(),
                anyInt(),
                anyLong(),
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        );

        assertThatThrownBy(() -> orderService.createOrder(owner.getId(), request(first, second)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("injected schedule failure");

        assertZero("SELECT COUNT(*) FROM `order`");
        assertZero("SELECT COUNT(*) FROM order_item");
        assertZero("SELECT COUNT(*) FROM schedule");
    }

    private void assertZero(String sql) {
        org.assertj.core.api.Assertions.assertThat(
                jdbcTemplate.queryForObject(sql, Long.class)).isZero();
    }

    private Equipment equipment(String name) {
        Equipment equipment = new Equipment();
        equipment.setName(name);
        equipment.setDailyPrice(new BigDecimal("100.00"));
        equipment.setDeposit(new BigDecimal("50.00"));
        equipment.setStock(1);
        equipment.setAvailableStock(1);
        equipment.setStatus("ON_SALE");
        equipmentMapper.insert(equipment);
        return equipment;
    }

    private User user() {
        User user = new User();
        user.setUsername("rollback_user_" + System.nanoTime());
        user.setPassword("not-used");
        user.setRole("USER");
        user.setStatus(1);
        userMapper.insert(user);
        return user;
    }

    private OrderRequest request(Equipment first, Equipment second) {
        OrderRequest request = new OrderRequest();
        request.setStartTime(START);
        request.setEndTime(END);
        request.setItems(List.of(
                item(first.getId()),
                item(second.getId())
        ));
        return request;
    }

    private OrderRequest.OrderItemRequest item(Long equipmentId) {
        OrderRequest.OrderItemRequest item = new OrderRequest.OrderItemRequest();
        item.setResourceType(ResourceType.EQUIPMENT);
        item.setResourceId(equipmentId);
        item.setQuantity(1);
        return item;
    }

    private void cleanIsolatedSchema() {
        jdbcTemplate.execute("DELETE FROM schedule");
        jdbcTemplate.execute("DELETE FROM order_item");
        jdbcTemplate.execute("DELETE FROM `order`");
        jdbcTemplate.execute("DELETE FROM maintenance_record");
        jdbcTemplate.execute("DELETE FROM equipment_image");
        jdbcTemplate.execute("DELETE FROM equipment");
        jdbcTemplate.execute("DELETE FROM photographer");
        jdbcTemplate.execute("DELETE FROM makeup_artist");
        jdbcTemplate.execute("DELETE FROM category");
        jdbcTemplate.execute("DELETE FROM `user`");
    }

    private static String requireEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " must be set for Phase 4 database tests");
        }
        return value;
    }

    private static String environmentOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}

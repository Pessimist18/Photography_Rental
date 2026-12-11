package com.photography.rental.db;

import com.photography.rental.dto.OrderDetailResponse;
import com.photography.rental.entity.Equipment;
import com.photography.rental.entity.Order;
import com.photography.rental.entity.OrderItem;
import com.photography.rental.entity.User;
import com.photography.rental.mapper.EquipmentMapper;
import com.photography.rental.mapper.OrderItemMapper;
import com.photography.rental.mapper.OrderMapper;
import com.photography.rental.mapper.UserMapper;
import com.photography.rental.service.OrderDetailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@EnabledIfEnvironmentVariable(named = "PHASE3_DB_TEST", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class OrderDetailDatabaseIntegrationTest {

    private static final Pattern MYSQL_DATABASE_PATTERN =
            Pattern.compile("^jdbc:mysql://[^/]+/([^?;/]+)");

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private EquipmentMapper equipmentMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderItemMapper orderItemMapper;

    @Autowired
    private OrderDetailService orderDetailService;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void isolatedDatabaseProperties(DynamicPropertyRegistry registry) {
        String url = requireEnvironment("PHASE3_TEST_DB_URL");
        Matcher matcher = MYSQL_DATABASE_PATTERN.matcher(url);
        if (!matcher.find()) {
            throw new IllegalStateException("PHASE3_TEST_DB_URL must be a MySQL JDBC URL");
        }
        String databaseName = matcher.group(1);
        if (!databaseName.startsWith("photography_rental_phase3_test_")
                && !databaseName.startsWith("photography_rental_phase3_ci_")) {
            throw new IllegalStateException(
                    "Refusing to run Phase 3 database tests outside an isolated Phase 3 schema: "
                            + databaseName
            );
        }

        String username = environmentOrDefault("PHASE3_TEST_DB_USERNAME", "root");
        String password = environmentOrDefault("PHASE3_TEST_DB_PASSWORD", "123456");
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> username);
        registry.add("spring.datasource.password", () -> password);
        registry.add("spring.flyway.enabled", () -> "false");
        registry.add("spring.task.scheduling.enabled", () -> "false");
        registry.add("app.jwt.secret", () -> "phase3-database-test-secret-at-least-32-bytes");
    }

    @Test
    void schemaContainsCurrentVersionedMigrations() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history "
                        + "WHERE success = 1 AND version IS NOT NULL ORDER BY installed_rank",
                String.class
        );

        assertThat(versions).containsExactly("1", "2", "3");
    }

    @Test
    void detailUsesOrderItemSnapshotsAndReturnsAdminUserSummary() {
        User owner = user("phase3_owner");
        User anotherUser = user("phase3_other");
        userMapper.insert(owner);
        userMapper.insert(anotherUser);

        Equipment equipment = equipment("Snapshot Camera");
        equipmentMapper.insert(equipment);

        Order order = order(owner.getId());
        orderMapper.insert(order);

        OrderItem equipmentItem = item(
                order.getId(), "EQUIPMENT", equipment.getId(), "Snapshot Camera",
                equipment.getId(), "Legacy Camera Name", "88.50", "200.00", 2, "177.00"
        );
        orderItemMapper.insert(equipmentItem);

        OrderItem photographerItem = item(
                order.getId(), "PHOTOGRAPHER", 999L, "Snapshot Photographer",
                null, null, "300.00", "50.00", 1, "300.00"
        );
        orderItemMapper.insert(photographerItem);

        // Change current master data after the order was placed. Detail must remain historical.
        equipment.setName("Current Camera Name");
        equipment.setDailyPrice(new BigDecimal("999.00"));
        equipment.setDeposit(new BigDecimal("888.00"));
        equipmentMapper.updateById(equipment);

        OrderDetailResponse userDetail =
                orderDetailService.getUserOrderDetail(order.getId(), owner.getId());

        assertThat(userDetail.getItems()).hasSize(2);
        assertThat(userDetail.getItems().get(0).getResourceNameSnapshot())
                .isEqualTo("Snapshot Camera");
        assertThat(userDetail.getItems().get(0).getDailyPriceSnapshot())
                .isEqualByComparingTo("88.50");
        assertThat(userDetail.getItems().get(0).getDepositSnapshot())
                .isEqualByComparingTo("200.00");
        assertThat(userDetail.getItems().get(1).getResourceNameSnapshot())
                .isEqualTo("Snapshot Photographer");
        assertThat(userDetail.getUser()).isNull();
        assertThat(userDetail.getRentalDays()).isEqualTo(3L);

        OrderDetailResponse adminDetail = orderDetailService.getAdminOrderDetail(order.getId());
        assertThat(adminDetail.getUser()).isNotNull();
        assertThat(adminDetail.getUser().getUsername()).isEqualTo("phase3_owner");

        assertThatThrownBy(() -> orderDetailService.getUserOrderDetail(order.getId(), anotherUser.getId()))
                .hasMessage("无权查看该订单");
    }

    private User user(String username) {
        User user = new User();
        user.setUsername(username);
        user.setPassword("not-used");
        user.setRealName(username);
        user.setRole("USER");
        user.setStatus(1);
        return user;
    }

    private Equipment equipment(String name) {
        Equipment equipment = new Equipment();
        equipment.setName(name);
        equipment.setDailyPrice(new BigDecimal("88.50"));
        equipment.setDeposit(new BigDecimal("200.00"));
        equipment.setStock(5);
        equipment.setAvailableStock(5);
        equipment.setStatus("ON_SALE");
        return equipment;
    }

    private Order order(Long userId) {
        Order order = new Order();
        order.setOrderNo("PHR-PHASE3-" + System.nanoTime());
        order.setUserId(userId);
        order.setTotalAmount(new BigDecimal("477.00"));
        order.setDepositAmount(new BigDecimal("250.00"));
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setActualAmount(new BigDecimal("727.00"));
        order.setStatus("PENDING");
        order.setStartTime(LocalDateTime.of(2026, 12, 10, 9, 0));
        order.setEndTime(LocalDateTime.of(2026, 12, 12, 18, 0));
        order.setRemark("phase3 database test");
        return order;
    }

    private OrderItem item(
            Long orderId,
            String resourceType,
            Long resourceId,
            String resourceName,
            Long equipmentId,
            String equipmentName,
            String dailyPrice,
            String deposit,
            int quantity,
            String subtotal) {
        OrderItem item = new OrderItem();
        item.setOrderId(orderId);
        item.setResourceType(resourceType);
        item.setResourceId(resourceId);
        item.setResourceName(resourceName);
        item.setEquipmentId(equipmentId);
        item.setEquipmentName(equipmentName);
        item.setDailyPrice(new BigDecimal(dailyPrice));
        item.setDeposit(new BigDecimal(deposit));
        item.setQuantity(quantity);
        item.setSubtotal(new BigDecimal(subtotal));
        return item;
    }

    private static String requireEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " must be set for Phase 3 database tests");
        }
        return value;
    }

    private static String environmentOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}

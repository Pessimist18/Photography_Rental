package com.photography.rental.db;

import com.photography.rental.common.BusinessException;
import com.photography.rental.dto.CategoryRequest;
import com.photography.rental.dto.EquipmentCreateRequest;
import com.photography.rental.dto.EquipmentUpdateRequest;
import com.photography.rental.dto.OrderDetailResponse;
import com.photography.rental.dto.OrderRequest;
import com.photography.rental.entity.Category;
import com.photography.rental.entity.Equipment;
import com.photography.rental.entity.Order;
import com.photography.rental.entity.Schedule;
import com.photography.rental.entity.User;
import com.photography.rental.mapper.EquipmentMapper;
import com.photography.rental.mapper.ScheduleMapper;
import com.photography.rental.mapper.UserMapper;
import com.photography.rental.service.CategoryService;
import com.photography.rental.service.EquipmentService;
import com.photography.rental.service.OrderDetailService;
import com.photography.rental.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@EnabledIfEnvironmentVariable(named = "PHASE5_DB_TEST", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class Phase5BusinessIntegrationTest {

    private static final Pattern MYSQL_DATABASE_PATTERN =
            Pattern.compile("^jdbc:mysql://[^/]+/([^?;/]+)");
    private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 8, 0);
    private static final LocalDateTime START = LocalDateTime.of(2030, 1, 10, 9, 0);
    private static final LocalDateTime END = LocalDateTime.of(2030, 1, 10, 18, 0);

    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private UserMapper userMapper;
    @Autowired private EquipmentMapper equipmentMapper;
    @Autowired private ScheduleMapper scheduleMapper;
    @Autowired private CategoryService categoryService;
    @Autowired private EquipmentService equipmentService;
    @Autowired private OrderService orderService;
    @Autowired private OrderDetailService orderDetailService;

    @MockBean
    private Clock businessClock;

    @DynamicPropertySource
    static void isolatedDatabaseProperties(DynamicPropertyRegistry registry) {
        String url = requireEnvironment("PHASE5_TEST_DB_URL");
        Matcher matcher = MYSQL_DATABASE_PATTERN.matcher(url);
        if (!matcher.find()) {
            throw new IllegalStateException("PHASE5_TEST_DB_URL must be a MySQL JDBC URL");
        }
        String databaseName = matcher.group(1);
        if (!databaseName.startsWith("photography_rental_phase5_test_")
                && !databaseName.startsWith("photography_rental_phase5_ci_")) {
            throw new IllegalStateException(
                    "Refusing to run Phase 5 database tests outside an isolated Phase 5 schema: "
                            + databaseName
            );
        }

        String username = environmentOrDefault("PHASE5_TEST_DB_USERNAME", "root");
        String password = environmentOrDefault("PHASE5_TEST_DB_PASSWORD", "123456");
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> username);
        registry.add("spring.datasource.password", () -> password);
        registry.add("spring.flyway.enabled", () -> "false");
        registry.add("spring.task.scheduling.enabled", () -> "false");
        registry.add("mybatis-plus.configuration.log-impl",
                () -> "org.apache.ibatis.logging.nologging.NoLoggingImpl");
        registry.add("app.order.status-refresh-interval", () -> "86400000");
        registry.add("app.jwt.secret", () -> "phase5-database-test-secret-at-least-32-bytes");
    }

    @BeforeEach
    void setUp() {
        when(businessClock.getZone()).thenReturn(ZoneId.of("Asia/Shanghai"));
        when(businessClock.instant()).thenReturn(
                NOW.atZone(ZoneId.of("Asia/Shanghai")).toInstant());
        cleanIsolatedSchema();
    }

    @Test
    void equipmentCreateEditAndQueryDoNotChangeStockDuringBasicEdit() {
        Category category = category("Cameras");
        Equipment equipment = createEquipment(category.getId(), "Camera A", "100.00", "20.00", 3);

        assertThat(equipment.getStock()).isEqualTo(3);
        assertThat(equipment.getAvailableStock()).isEqualTo(3);

        EquipmentUpdateRequest update = new EquipmentUpdateRequest();
        update.setCategoryId(category.getId());
        update.setName("Camera A Updated");
        update.setBrand("Brand");
        update.setModel("Model 2");
        update.setDescription("updated");
        update.setDailyPrice(new BigDecimal("135.50"));
        update.setDeposit(new BigDecimal("25.00"));
        update.setStatus("OFF_SALE");

        Equipment updated = equipmentService.updateEquipment(equipment.getId(), update);

        assertThat(updated.getName()).isEqualTo("Camera A Updated");
        assertThat(updated.getDailyPrice()).isEqualByComparingTo("135.50");
        assertThat(updated.getDeposit()).isEqualByComparingTo("25.00");
        assertThat(updated.getStatus()).isEqualTo("OFF_SALE");
        assertThat(updated.getStock()).isEqualTo(3);
        assertThat(equipmentService.getAdminPage("Updated", 1, 10).getTotal()).isEqualTo(1);
    }

    @Test
    void legalStockAdjustmentUsesPeakBookedAndActiveOccupation() {
        Equipment equipment = equipment("Peak Camera", 5);
        Long orderId = insertOrder(user("peak_owner").getId()).getId();
        insertSchedule(equipment.getId(), orderId, START, END.plusDays(1), 2, "BOOKED");
        insertSchedule(equipment.getId(), orderId, END.plusDays(2), END.plusDays(3), 3, "ACTIVE");

        Equipment adjusted = equipmentService.adjustStock(equipment.getId(), 3);

        assertThat(adjusted.getStock()).isEqualTo(3);
        assertThat(adjusted.getAvailableStock()).isEqualTo(3);
    }

    @Test
    void stockBelowOccupiedPeakIsRejectedWithoutWriting() {
        Equipment equipment = equipment("Occupied Camera", 3);
        User owner = user("occupied_owner");
        Order order = orderService.createOrder(owner.getId(), equipmentRequest(equipment.getId(), 2));

        assertThatThrownBy(() -> equipmentService.adjustStock(equipment.getId(), 1))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("占用峰值 2");

        Equipment stored = equipmentMapper.selectById(equipment.getId());
        assertThat(stored.getStock()).isEqualTo(3);
        assertThat(stored.getAvailableStock()).isEqualTo(3);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM schedule WHERE order_id = ?",
                Long.class,
                order.getId()
        )).isEqualTo(1);
    }

    @Test
    void concurrentOrderAndStockAdjustmentCannotBothUseRemovedCapacity() throws Exception {
        Equipment equipment = equipment("Race Camera", 1);
        User owner = user("race_owner");

        List<Attempt<Void>> attempts = runConcurrently(List.of(
                () -> attempt(() -> {
                    orderService.createOrder(
                            owner.getId(), equipmentRequest(equipment.getId(), 1));
                    return null;
                }),
                () -> attempt(() -> {
                    equipmentService.adjustStock(equipment.getId(), 0);
                    return null;
                })
        ));

        assertThat(attempts).filteredOn(Attempt::isSuccess).hasSize(1);
        assertThat(attempts).filteredOn(attempt -> !attempt.isSuccess()).hasSize(1);

        Equipment stored = equipmentMapper.selectById(equipment.getId());
        long orders = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM `order`", Long.class);
        if (orders == 1) {
            assertThat(stored.getStock()).isEqualTo(1);
            assertThat(stored.getAvailableStock()).isEqualTo(1);
        } else {
            assertThat(stored.getStock()).isZero();
            assertThat(stored.getAvailableStock()).isZero();
        }
    }

    @Test
    void categoryCrudAndReferencedCategoryDeleteProtection() {
        Category category = category("Lights");
        CategoryRequest update = new CategoryRequest();
        update.setName("Lighting");
        update.setIcon("Sunny");
        update.setSort(7);

        Category updated = categoryService.updateCategory(category.getId(), update);
        assertThat(updated.getName()).isEqualTo("Lighting");
        assertThat(updated.getSort()).isEqualTo(7);

        Equipment equipment = createEquipment(category.getId(), "Softbox", "30.00", "10.00", 2);
        assertThatThrownBy(() -> categoryService.deleteCategory(category.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("仍被器材引用");

        equipmentMapper.deleteById(equipment.getId());
        categoryService.deleteCategory(category.getId());
        assertThat(categoryService.getById(category.getId())).isNull();
    }

    @Test
    void concurrentEquipmentCreationAndCategoryDeletionCannotBothSucceed() throws Exception {
        Category category = category("Concurrent Delete");

        List<Attempt<Void>> attempts = runConcurrently(List.of(
                () -> attempt(() -> {
                    createEquipment(
                            category.getId(),
                            "Race Equipment",
                            "120.00",
                            "30.00",
                            1);
                    return null;
                }),
                () -> attempt(() -> {
                    categoryService.deleteCategory(category.getId());
                    return null;
                })
        ));

        assertThat(attempts).filteredOn(Attempt::isSuccess).hasSize(1);

        Long referencedEquipment = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM equipment WHERE category_id = ?",
                Long.class,
                category.getId()
        );
        if (attempts.get(1).isSuccess()) {
            assertThat(referencedEquipment).isZero();
            assertThat(categoryService.getById(category.getId())).isNull();
        } else {
            assertThat(referencedEquipment).isEqualTo(1);
            assertThat(categoryService.getById(category.getId())).isNotNull();
        }
    }

    @Test
    void equipmentPriceEditDoesNotRewriteHistoricalOrderSnapshots() {
        Category category = category("History");
        Equipment equipment = createEquipment(category.getId(), "Snapshot Camera", "100.00", "20.00", 2);
        User owner = user("history_owner_phase5");
        Order order = orderService.createOrder(owner.getId(), equipmentRequest(equipment.getId(), 1));

        EquipmentUpdateRequest update = new EquipmentUpdateRequest();
        update.setCategoryId(category.getId());
        update.setName("Renamed Camera");
        update.setDailyPrice(new BigDecimal("999.00"));
        update.setDeposit(new BigDecimal("888.00"));
        update.setStatus("ON_SALE");
        equipmentService.updateEquipment(equipment.getId(), update);

        OrderDetailResponse detail = orderDetailService.getUserOrderDetail(
                order.getId(), owner.getId());

        assertThat(detail.getTotalAmount()).isEqualByComparingTo("100.00");
        assertThat(detail.getDepositAmount()).isEqualByComparingTo("20.00");
        assertThat(detail.getItems()).hasSize(1);
        assertThat(detail.getItems().get(0).getResourceNameSnapshot())
                .isEqualTo("Snapshot Camera");
        assertThat(detail.getItems().get(0).getDailyPriceSnapshot())
                .isEqualByComparingTo("100.00");
        assertThat(detail.getItems().get(0).getDepositSnapshot())
                .isEqualByComparingTo("20.00");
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

    private Category category(String name) {
        CategoryRequest request = new CategoryRequest();
        request.setName(name);
        request.setIcon("Camera");
        request.setSort(1);
        return categoryService.createCategory(request);
    }

    private Equipment createEquipment(
            Long categoryId,
            String name,
            String dailyPrice,
            String deposit,
            int stock) {
        EquipmentCreateRequest request = new EquipmentCreateRequest();
        request.setCategoryId(categoryId);
        request.setName(name);
        request.setBrand("Brand");
        request.setModel("Model");
        request.setDescription("phase5 integration test");
        request.setDailyPrice(new BigDecimal(dailyPrice));
        request.setDeposit(new BigDecimal(deposit));
        request.setStock(stock);
        request.setStatus("ON_SALE");
        return equipmentService.createEquipment(request);
    }

    private Equipment equipment(String name, int stock) {
        Category category = category("Category-" + System.nanoTime());
        return createEquipment(category.getId(), name, "100.00", "50.00", stock);
    }

    private User user(String prefix) {
        User user = new User();
        user.setUsername(prefix + "_" + System.nanoTime());
        user.setPassword("not-used");
        user.setRealName(prefix);
        user.setRole("USER");
        user.setStatus(1);
        userMapper.insert(user);
        return user;
    }

    private Order insertOrder(Long userId) {
        Order order = new Order();
        order.setOrderNo("PHR-PHASE5-" + System.nanoTime());
        order.setUserId(userId);
        order.setTotalAmount(new BigDecimal("100.00"));
        order.setDepositAmount(new BigDecimal("50.00"));
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setActualAmount(new BigDecimal("150.00"));
        order.setStatus("PENDING");
        order.setStartTime(START);
        order.setEndTime(END);
        orderService.save(order);
        return order;
    }

    private void insertSchedule(
            Long equipmentId,
            Long orderId,
            LocalDateTime start,
            LocalDateTime end,
            int quantity,
            String status) {
        Schedule schedule = new Schedule();
        schedule.setResourceType("EQUIPMENT");
        schedule.setResourceId(equipmentId);
        schedule.setEquipmentId(equipmentId);
        schedule.setQuantity(quantity);
        schedule.setOrderId(orderId);
        schedule.setStartTime(start);
        schedule.setEndTime(end);
        schedule.setStatus(status);
        scheduleMapper.insert(schedule);
    }

    private OrderRequest equipmentRequest(Long equipmentId, int quantity) {
        OrderRequest request = new OrderRequest();
        request.setStartTime(START);
        request.setEndTime(END);
        request.setItems(List.of(item(equipmentId, quantity)));
        request.setRemark("phase5 integration test");
        return request;
    }

    private OrderRequest.OrderItemRequest item(Long equipmentId, int quantity) {
        OrderRequest.OrderItemRequest item = new OrderRequest.OrderItemRequest();
        item.setResourceType(com.photography.rental.common.ResourceType.EQUIPMENT);
        item.setResourceId(equipmentId);
        item.setQuantity(quantity);
        return item;
    }

    private <T> List<Attempt<T>> runConcurrently(List<Callable<Attempt<T>>> tasks)
            throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Attempt<T>>> futures = new ArrayList<>();
        try {
            for (Callable<Attempt<T>> task : tasks) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await(5, TimeUnit.SECONDS);
                    return task.call();
                }));
            }
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<Attempt<T>> results = new ArrayList<>();
            for (Future<Attempt<T>> future : futures) {
                results.add(future.get(15, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            executor.shutdownNow();
        }
    }

    private <T> Attempt<T> attempt(Callable<T> action) {
        try {
            return Attempt.ofSuccess(action.call());
        } catch (Throwable error) {
            return Attempt.ofFailure(error);
        }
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

    private record Attempt<T>(T value, Throwable error) {

        static <T> Attempt<T> ofSuccess(T value) {
            return new Attempt<>(value, null);
        }

        static <T> Attempt<T> ofFailure(Throwable error) {
            return new Attempt<>(null, error);
        }

        boolean isSuccess() {
            return error == null;
        }
    }

    private static String requireEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " must be set for Phase 5 database tests");
        }
        return value;
    }

    private static String environmentOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}

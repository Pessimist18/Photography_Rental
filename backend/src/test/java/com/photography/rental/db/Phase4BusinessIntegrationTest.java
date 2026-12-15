package com.photography.rental.db;

import com.photography.rental.common.BusinessException;
import com.photography.rental.common.OrderStatusRules;
import com.photography.rental.common.ResourceType;
import com.photography.rental.dto.OrderDetailResponse;
import com.photography.rental.dto.OrderRequest;
import com.photography.rental.entity.Equipment;
import com.photography.rental.entity.MakeupArtist;
import com.photography.rental.entity.Order;
import com.photography.rental.entity.OrderItem;
import com.photography.rental.entity.Photographer;
import com.photography.rental.entity.Schedule;
import com.photography.rental.entity.User;
import com.photography.rental.mapper.EquipmentMapper;
import com.photography.rental.mapper.MakeupArtistMapper;
import com.photography.rental.mapper.OrderItemMapper;
import com.photography.rental.mapper.OrderMapper;
import com.photography.rental.mapper.PhotographerMapper;
import com.photography.rental.mapper.ScheduleMapper;
import com.photography.rental.mapper.UserMapper;
import com.photography.rental.service.MakeupArtistService;
import com.photography.rental.service.EquipmentService;
import com.photography.rental.service.OrderDetailService;
import com.photography.rental.service.OrderService;
import com.photography.rental.service.PhotographerService;
import com.photography.rental.service.ScheduleService;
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
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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

@EnabledIfEnvironmentVariable(named = "PHASE4_DB_TEST", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class Phase4BusinessIntegrationTest {

    private static final Pattern MYSQL_DATABASE_PATTERN =
            Pattern.compile("^jdbc:mysql://[^/]+/([^?;/]+)");
    private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 8, 0);
    private static final LocalDateTime START = LocalDateTime.of(2030, 1, 10, 9, 0);
    private static final LocalDateTime END = LocalDateTime.of(2030, 1, 10, 18, 0);

    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private UserMapper userMapper;
    @Autowired private EquipmentMapper equipmentMapper;
    @Autowired private PhotographerMapper photographerMapper;
    @Autowired private MakeupArtistMapper makeupArtistMapper;
    @Autowired private OrderMapper orderMapper;
    @Autowired private OrderItemMapper orderItemMapper;
    @Autowired private ScheduleMapper scheduleMapper;
    @Autowired private OrderService orderService;
    @Autowired private OrderDetailService orderDetailService;
    @Autowired private ScheduleService scheduleService;
    @Autowired private EquipmentService equipmentService;
    @Autowired private PhotographerService photographerService;
    @Autowired private MakeupArtistService makeupArtistService;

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
                NOW.atZone(ZoneId.of("Asia/Shanghai")).toInstant());
        cleanIsolatedSchema();
    }

    @Test
    void schemaContainsCurrentMigrationsAndLogicalDeleteColumns() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history "
                        + "WHERE success = 1 AND version IS NOT NULL ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).containsExactly("1", "2", "3");
        assertThat(columnNames("photographer")).contains("deleted");
        assertThat(columnNames("makeup_artist")).contains("deleted");
    }

    @Test
    void concurrentOrdersCannotOversellLastEquipmentUnit() throws Exception {
        Equipment equipment = equipment("Last Camera", 1);
        Long firstUser = user("stock_user_a").getId();
        Long secondUser = user("stock_user_b").getId();

        List<Attempt<Order>> attempts = runConcurrently(List.of(
                () -> attemptCreate(firstUser, equipmentRequest(equipment.getId())),
                () -> attemptCreate(secondUser, equipmentRequest(equipment.getId()))
        ));

        assertThat(attempts).filteredOn(Attempt::isSuccess).hasSize(1);
        assertThat(attempts).filteredOn(attempt -> !attempt.isSuccess()).hasSize(1);
        assertThat(attempts.stream().filter(attempt -> !attempt.isSuccess())
                .map(Attempt::businessCode).toList()).containsExactly(409);
        assertThat(occupied(equipment.getId())).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM `order`", Long.class))
                .isEqualTo(1);
    }

    @Test
    void duplicateRequestIdReturnsSameOrderWithoutDoubleBooking() {
        Equipment equipment = equipment("Idempotent Camera", 2);
        Long ownerId = user("idempotent_owner").getId();
        OrderRequest request = equipmentRequest(equipment.getId(), 1);
        request.setRequestId("0123456789abcdef0123456789abcdef");

        Order first = orderService.createOrder(ownerId, request);
        Order second = orderService.createOrder(ownerId, request);

        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(second.getOrderNo()).isEqualTo(first.getOrderNo());
        assertThat(second.getOrderNo()).isEqualTo("0123456789abcdef0123456789abcdef");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM `order`", Long.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM order_item", Long.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM schedule", Long.class)).isEqualTo(1);
        assertThat(occupied(equipment.getId())).isEqualTo(1);
    }

    @Test
    void equipmentAvailabilityReflectsReservationAndSingleRelease() {
        Equipment equipment = equipment("Availability Camera", 3);
        User owner = user("availability_owner");
        Order order = orderService.createOrder(owner.getId(), equipmentRequest(equipment.getId(), 2));

        Equipment reserved = equipmentWithId(equipment.getId());
        assertThat(reserved.getStock()).isEqualTo(3);
        assertThat(reserved.getCapacityStock()).isEqualTo(3);
        assertThat(reserved.getAvailableStock()).isEqualTo(1);

        orderService.cancelOrder(order.getId(), owner.getId());
        assertThat(equipmentWithId(equipment.getId()).getAvailableStock()).isEqualTo(3);
        assertThatThrownBy(() -> orderService.cancelOrder(order.getId(), owner.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("不允许取消");
        assertThat(equipmentWithId(equipment.getId()).getAvailableStock()).isEqualTo(3);
    }

    @Test
    void concurrentOrdersCannotDoubleBookSamePersonnelPeriod() throws Exception {
        Photographer photographer = photographer("Exclusive Photographer");
        Long firstUser = user("person_user_a").getId();
        Long secondUser = user("person_user_b").getId();

        List<Attempt<Order>> attempts = runConcurrently(List.of(
                () -> attemptCreate(firstUser, personnelRequest(
                        ResourceType.PHOTOGRAPHER, photographer.getId())),
                () -> attemptCreate(secondUser, personnelRequest(
                        ResourceType.PHOTOGRAPHER, photographer.getId()))
        ));

        assertThat(attempts).filteredOn(Attempt::isSuccess).hasSize(1);
        assertThat(attempts.stream().filter(attempt -> !attempt.isSuccess())
                .map(Attempt::businessCode).toList()).containsExactly(409);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM schedule WHERE resource_type = 'PHOTOGRAPHER' "
                        + "AND resource_id = ? AND status = 'BOOKED'",
                Long.class,
                photographer.getId())).isEqualTo(1);
    }

    @Test
    void multiResourceOrdersWithOppositeRequestOrderBothComplete() throws Exception {
        Equipment firstEquipment = equipment("Cross Camera A", 2);
        Equipment secondEquipment = equipment("Cross Camera B", 2);
        Photographer firstPhotographer = photographer("Cross Photographer A");
        Photographer secondPhotographer = photographer("Cross Photographer B");
        Long firstUser = user("cross_user_a").getId();
        Long secondUser = user("cross_user_b").getId();

        List<Attempt<Order>> attempts = runConcurrently(List.of(
                () -> attemptCreate(firstUser, request(
                        item(ResourceType.EQUIPMENT, firstEquipment.getId()),
                        item(ResourceType.PHOTOGRAPHER, firstPhotographer.getId()),
                        item(ResourceType.EQUIPMENT, secondEquipment.getId())
                )),
                () -> attemptCreate(secondUser, request(
                        item(ResourceType.EQUIPMENT, secondEquipment.getId()),
                        item(ResourceType.PHOTOGRAPHER, secondPhotographer.getId()),
                        item(ResourceType.EQUIPMENT, firstEquipment.getId())
                ))
        ));

        assertThat(attempts).allMatch(Attempt::isSuccess);
        assertThat(occupied(firstEquipment.getId())).isEqualTo(2);
        assertThat(occupied(secondEquipment.getId())).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM schedule", Long.class))
                .isEqualTo(6);
    }

    @Test
    void concurrentCancelAndApproveDoNotOverwriteStatus() throws Exception {
        Equipment equipment = equipment("Status Camera", 1);
        User owner = user("status_owner");
        Order order = orderService.createOrder(owner.getId(), equipmentRequest(equipment.getId()));

        List<Attempt<Void>> attempts = runConcurrently(List.of(
                () -> attempt(() -> {
                    orderService.cancelOrder(order.getId(), owner.getId());
                    return null;
                }),
                () -> attempt(() -> {
                    orderService.approveOrder(order.getId());
                    return null;
                })
        ));

        assertThat(attempts).filteredOn(Attempt::isSuccess).hasSize(1);
        assertThat(attempts.stream().filter(attempt -> !attempt.isSuccess())
                .map(Attempt::businessCode).toList()).containsExactly(409);

        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM `order` WHERE id = ?", String.class, order.getId());
        assertThat(status).isIn(OrderStatusRules.PAID, OrderStatusRules.CANCELLED);
        String scheduleStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM schedule WHERE order_id = ?", String.class, order.getId());
        assertThat(scheduleStatus).isEqualTo(
                OrderStatusRules.PAID.equals(status) ? "BOOKED" : "CANCELLED");
    }

    @Test
    void paidOrderCannotBeCancelledByUserWithoutRefundWorkflow() {
        Equipment equipment = equipment("Paid Camera", 1);
        User owner = user("paid_owner");
        Order order = orderService.createOrder(owner.getId(), equipmentRequest(equipment.getId()));
        orderService.approveOrder(order.getId());

        assertThatThrownBy(() -> orderService.cancelOrder(order.getId(), owner.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("没有退款流程");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM `order` WHERE id = ?", String.class, order.getId()))
                .isEqualTo(OrderStatusRules.PAID);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM schedule WHERE order_id = ?", String.class, order.getId()))
                .isEqualTo("BOOKED");
    }

    @Test
    void repeatedCancelAndApproveRequestsAreRejected() {
        Equipment equipment = equipment("Repeat Camera", 2);
        User owner = user("repeat_owner");

        Order cancelled = orderService.createOrder(
                owner.getId(), equipmentRequest(equipment.getId()));
        orderService.cancelOrder(cancelled.getId(), owner.getId());
        assertThatThrownBy(() -> orderService.cancelOrder(cancelled.getId(), owner.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("不允许取消");

        Order approved = orderService.createOrder(
                owner.getId(), equipmentRequest(equipment.getId()));
        orderService.approveOrder(approved.getId());
        assertThatThrownBy(() -> orderService.approveOrder(approved.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("只有待审核订单");
    }

    @Test
    void pastStartAndInvalidEndTimeAreRejectedBeforeWrites() {
        Equipment equipment = equipment("Time Camera", 1);
        Long ownerId = user("time_owner").getId();

        OrderRequest past = request(NOW.minusDays(2), NOW.minusDays(1),
                item(ResourceType.EQUIPMENT, equipment.getId()));
        assertThatThrownBy(() -> orderService.createOrder(ownerId, past))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("必须晚于当前时间");

        OrderRequest invalidEnd = request(END, START,
                item(ResourceType.EQUIPMENT, equipment.getId()));
        assertThatThrownBy(() -> orderService.createOrder(ownerId, invalidEnd))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("开始时间必须早于结束时间");

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM `order`", Long.class))
                .isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM schedule", Long.class))
                .isZero();
    }

    @Test
    void personnelWithActiveScheduleCannotBeDeleted() {
        Photographer photographer = photographer("Busy Photographer");
        MakeupArtist makeupArtist = makeupArtist("Busy Makeup");
        User owner = user("delete_owner");
        Order order = insertOrder(owner.getId(), OrderStatusRules.PENDING);

        scheduleService.createSchedule(ResourceType.PHOTOGRAPHER, photographer.getId(), 1,
                order.getId(), START, END);
        scheduleService.createSchedule(ResourceType.MAKEUP_ARTIST, makeupArtist.getId(), 1,
                order.getId(), START, END);

        assertThatThrownBy(() -> photographerService.delete(photographer.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("未完成预约");
        assertThatThrownBy(() -> makeupArtistService.delete(makeupArtist.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("未完成预约");
        assertThat(deletedFlag("photographer", photographer.getId())).isZero();
        assertThat(deletedFlag("makeup_artist", makeupArtist.getId())).isZero();
    }

    @Test
    void adminCanForceCompleteOverdueOrderAndReleaseSchedule() {
        MakeupArtist makeupArtist = makeupArtist("Overdue Makeup");
        User owner = user("overdue_owner");
        Order order = insertOrder(owner.getId(), OrderStatusRules.OVERDUE);
        Schedule schedule = scheduleService.createSchedule(
                ResourceType.MAKEUP_ARTIST, makeupArtist.getId(), 1,
                order.getId(), START, END);
        scheduleService.activateSchedule(schedule.getId());

        assertThat(scheduleStatus(schedule.getId())).isEqualTo("ACTIVE");
        assertThatThrownBy(() -> makeupArtistService.delete(makeupArtist.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("未完成预约");

        orderService.adminCompleteOrder(order.getId());

        assertThat(orderStatus(order.getId())).isEqualTo(OrderStatusRules.COMPLETED);
        assertThat(scheduleStatus(schedule.getId())).isEqualTo("COMPLETED");
        makeupArtistService.delete(makeupArtist.getId());
        assertThat(deletedFlag("makeup_artist", makeupArtist.getId())).isEqualTo(1);
    }

    @Test
    void adminForceCompleteRejectsOrdersThatAreNotRentingOrOverdue() {
        User owner = user("not_completable_owner");
        Order pending = insertOrder(owner.getId(), OrderStatusRules.PENDING);
        Order completed = insertOrder(owner.getId(), OrderStatusRules.COMPLETED);

        assertThatThrownBy(() -> orderService.adminCompleteOrder(pending.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("只有租赁中或已逾期订单");
        assertThatThrownBy(() -> orderService.adminCompleteOrder(completed.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("只有租赁中或已逾期订单");
        assertThat(orderStatus(pending.getId())).isEqualTo(OrderStatusRules.PENDING);
    }

    @Test
    void staleScheduleOnTerminalOrderDoesNotBlockPersonnelDeletion() {
        MakeupArtist completedArtist = makeupArtist("Stale Completed Makeup");
        MakeupArtist cancelledArtist = makeupArtist("Stale Cancelled Makeup");
        User owner = user("stale_owner");
        Order completed = insertOrder(owner.getId(), OrderStatusRules.COMPLETED);
        Order cancelled = insertOrder(owner.getId(), OrderStatusRules.CANCELLED);
        scheduleService.createSchedule(ResourceType.MAKEUP_ARTIST,
                completedArtist.getId(), 1, completed.getId(), START, END);
        scheduleService.createSchedule(ResourceType.MAKEUP_ARTIST,
                cancelledArtist.getId(), 1, cancelled.getId(), START, END);

        makeupArtistService.delete(completedArtist.getId());
        makeupArtistService.delete(cancelledArtist.getId());

        assertThat(deletedFlag("makeup_artist", completedArtist.getId())).isEqualTo(1);
        assertThat(deletedFlag("makeup_artist", cancelledArtist.getId())).isEqualTo(1);
    }

    @Test
    void unreferencedPersonnelIsLogicallyDeletedAndHiddenFromActiveQueries() {
        Photographer photographer = photographer("Free Photographer");
        MakeupArtist makeupArtist = makeupArtist("Free Makeup");

        photographerService.delete(photographer.getId());
        makeupArtistService.delete(makeupArtist.getId());

        assertThat(photographerService.getById(photographer.getId())).isNull();
        assertThat(makeupArtistService.getById(makeupArtist.getId())).isNull();
        assertThat(deletedFlag("photographer", photographer.getId())).isEqualTo(1);
        assertThat(deletedFlag("makeup_artist", makeupArtist.getId())).isEqualTo(1);
        assertThat(photographerService.listAvailable(null)).isEmpty();
        assertThat(makeupArtistService.listAvailable(null)).isEmpty();
    }

    @Test
    void logicallyDeletedPersonnelKeepsHistoricalOrderSnapshotReadable() {
        User owner = user("history_owner");
        Photographer photographer = photographer("Snapshot Photographer");
        Order order = insertOrder(owner.getId(), OrderStatusRules.COMPLETED);
        OrderItem item = new OrderItem();
        item.setOrderId(order.getId());
        item.setResourceType(ResourceType.PHOTOGRAPHER.name());
        item.setResourceId(photographer.getId());
        item.setResourceName("Snapshot Photographer");
        item.setDailyPrice(new BigDecimal("300.00"));
        item.setDeposit(BigDecimal.ZERO);
        item.setQuantity(1);
        item.setSubtotal(new BigDecimal("300.00"));
        orderItemMapper.insert(item);

        photographerService.delete(photographer.getId());
        OrderDetailResponse detail = orderDetailService.getUserOrderDetail(
                order.getId(), owner.getId());

        assertThat(detail.getItems()).hasSize(1);
        assertThat(detail.getItems().get(0).getResourceNameSnapshot())
                .isEqualTo("Snapshot Photographer");
        assertThat(deletedFlag("photographer", photographer.getId())).isEqualTo(1);
    }

    @Test
    void revenueTrendExcludesRefundableDeposit() {
        User owner = user("revenue_owner");
        Order completed = new Order();
        completed.setOrderNo("PHR-REVENUE-" + System.nanoTime());
        completed.setUserId(owner.getId());
        completed.setTotalAmount(new BigDecimal("100.00"));
        completed.setDepositAmount(new BigDecimal("999.00"));
        completed.setDiscountAmount(new BigDecimal("10.00"));
        completed.setActualAmount(new BigDecimal("1089.00"));
        completed.setStatus(OrderStatusRules.COMPLETED);
        completed.setStartTime(START);
        completed.setEndTime(END);
        orderMapper.insert(completed);

        List<Map<String, Object>> trend = orderMapper.selectRevenueTrend(7);

        assertThat(trend).hasSize(1);
        assertThat(new BigDecimal(String.valueOf(trend.get(0).get("revenue"))))
                .isEqualByComparingTo("90.00");
    }

    private Attempt<Order> attemptCreate(Long userId, OrderRequest request) {
        return attempt(() -> orderService.createOrder(userId, request));
    }

    private <T> Attempt<T> attempt(Callable<T> action) {
        try {
            return Attempt.ofSuccess(action.call());
        } catch (Throwable error) {
            return Attempt.ofFailure(error);
        }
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

    private Equipment equipment(String name, int stock) {
        Equipment equipment = new Equipment();
        equipment.setName(name);
        equipment.setDailyPrice(new BigDecimal("100.00"));
        equipment.setDeposit(new BigDecimal("50.00"));
        equipment.setStock(stock);
        equipment.setAvailableStock(stock);
        equipment.setStatus("ON_SALE");
        equipmentMapper.insert(equipment);
        return equipment;
    }

    private Photographer photographer(String name) {
        Photographer photographer = new Photographer();
        photographer.setName(name);
        photographer.setDailyPrice(new BigDecimal("300.00"));
        photographer.setDeposit(BigDecimal.ZERO);
        photographer.setStatus("AVAILABLE");
        photographerMapper.insert(photographer);
        return photographer;
    }

    private MakeupArtist makeupArtist(String name) {
        MakeupArtist makeupArtist = new MakeupArtist();
        makeupArtist.setName(name);
        makeupArtist.setDailyPrice(new BigDecimal("200.00"));
        makeupArtist.setDeposit(BigDecimal.ZERO);
        makeupArtist.setStatus("AVAILABLE");
        makeupArtistMapper.insert(makeupArtist);
        return makeupArtist;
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

    private Order insertOrder(Long userId, String status) {
        Order order = new Order();
        order.setOrderNo("PHR-PHASE4-" + System.nanoTime());
        order.setUserId(userId);
        order.setTotalAmount(new BigDecimal("100.00"));
        order.setDepositAmount(new BigDecimal("50.00"));
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setActualAmount(new BigDecimal("150.00"));
        order.setStatus(status);
        order.setStartTime(START);
        order.setEndTime(END);
        orderMapper.insert(order);
        return order;
    }

    private OrderRequest equipmentRequest(Long equipmentId) {
        return request(item(ResourceType.EQUIPMENT, equipmentId));
    }

    private OrderRequest equipmentRequest(Long equipmentId, int quantity) {
        OrderRequest.OrderItemRequest orderItem = item(ResourceType.EQUIPMENT, equipmentId);
        orderItem.setQuantity(quantity);
        return request(orderItem);
    }

    private OrderRequest personnelRequest(ResourceType resourceType, Long resourceId) {
        return request(item(resourceType, resourceId));
    }

    private OrderRequest request(OrderRequest.OrderItemRequest... items) {
        return request(START, END, items);
    }

    private OrderRequest request(
            LocalDateTime start,
            LocalDateTime end,
            OrderRequest.OrderItemRequest... items) {
        OrderRequest request = new OrderRequest();
        request.setStartTime(start);
        request.setEndTime(end);
        request.setItems(List.of(items));
        request.setRemark("phase4 integration test");
        return request;
    }

    private OrderRequest.OrderItemRequest item(ResourceType type, Long id) {
        OrderRequest.OrderItemRequest item = new OrderRequest.OrderItemRequest();
        item.setResourceType(type);
        item.setResourceId(id);
        item.setQuantity(1);
        return item;
    }

    private long occupied(Long equipmentId) {
        return scheduleMapper.sumEquipmentOccupiedQuantity(equipmentId, START, END);
    }

    private Equipment equipmentWithId(Long equipmentId) {
        return equipmentService.getAdminPage(null, 1, 10, START, END)
                .getRecords().stream()
                .filter(item -> item.getId().equals(equipmentId))
                .findFirst()
                .orElseThrow();
    }

    private List<String> columnNames(String tableName) {
        return jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.columns "
                        + "WHERE table_schema = DATABASE() AND table_name = ?",
                String.class,
                tableName
        );
    }

    private int deletedFlag(String tableName, Long id) {
        return jdbcTemplate.queryForObject(
                "SELECT deleted FROM `" + tableName + "` WHERE id = ?",
                Integer.class,
                id
        );
    }

    private String orderStatus(Long orderId) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM `order` WHERE id = ?", String.class, orderId);
    }

    private String scheduleStatus(Long scheduleId) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM schedule WHERE id = ?", String.class, scheduleId);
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

        int businessCode() {
            return error instanceof BusinessException businessException
                    ? businessException.getCode()
                    : -1;
        }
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

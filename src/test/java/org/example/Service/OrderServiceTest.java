package org.example.Service;

import org.example.DTO.OrderRequestDTO;
import org.example.Entity.*;
import org.example.Entity.Order;
import org.example.Exception.BusinessException;
import org.example.Exception.NotFoundException;
import org.example.Repository.OrderRepository;
import org.example.Repository.ProductRepository;
import org.example.Utils.HibernateUtils;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService Tests")
class OrderServiceTest {

    @Mock private OrderRepository orderRepo;
    @Mock private ProductRepository productRepo;
    @Mock private Session session;
    @Mock private Transaction transaction;

    private OrderService orderService;

    // Helper — tạo product giả nhanh
    private Product makeProduct(String name, double price, int stock) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(price);
        p.setStock(stock);
        return p;
    }

    // Helper — tạo user giả nhanh
    private User makeUser() {
        User u = new User();
        u.setName("Test User");
        u.setEmail("test@email.com");
        return u;
    }

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepo, productRepo);
    }

    // ✅ Test 1: Tạo order thành công
    @Test
    @DisplayName("createOrder — thành công với stock đủ")
    void createOrder_success() {
        try (MockedStatic<HibernateUtils> mockedHibernate =
                     mockStatic(HibernateUtils.class)) {

            // Arrange
            mockedHibernate.when(HibernateUtils::openSession).thenReturn(session);
            when(session.beginTransaction()).thenReturn(transaction);
            when(session.get(User.class, 1L)).thenReturn(makeUser());

            Product product = makeProduct("iPhone", 999.0, 5); // stock = 5
            when(productRepo.findById(session, 1L)).thenReturn(product);

            OrderRequestDTO dto = new OrderRequestDTO();
            dto.setUserId(1L);
            dto.setItems(Map.of(1L, 2)); // mua 2, stock có 5 → đủ

            // Act + Assert
            assertDoesNotThrow(() -> orderService.createOrder(dto));

            // Stock phải giảm từ 5 → 3
            assertEquals(3, product.getStock());
            verify(orderRepo, times(1)).save(eq(session), any(Order.class));
            verify(transaction, times(1)).commit();
        }
    }

    // ❌ Test 2: User không tồn tại → throw NotFoundException
    @Test
    @DisplayName("createOrder — user không tồn tại phải throw NotFoundException")
    void createOrder_userNotFound_throwsException() {
        try (MockedStatic<HibernateUtils> mockedHibernate =
                     mockStatic(HibernateUtils.class)) {

            mockedHibernate.when(HibernateUtils::openSession).thenReturn(session);
            when(session.beginTransaction()).thenReturn(transaction);
            when(session.get(User.class, 99L)).thenReturn(null); // user không tồn tại

            OrderRequestDTO dto = new OrderRequestDTO();
            dto.setUserId(99L);
            dto.setItems(Map.of(1L, 1));

            assertThrows(NotFoundException.class,
                    () -> orderService.createOrder(dto));

            // Phải rollback, không commit
            verify(transaction, never()).commit();
            verify(transaction, times(1)).rollback();
        }
    }

    // ❌ Test 3: Stock không đủ → throw BusinessException
    @Test
    @DisplayName("createOrder — stock không đủ phải throw BusinessException")
    void createOrder_notEnoughStock_throwsException() {
        try (MockedStatic<HibernateUtils> mockedHibernate =
                     mockStatic(HibernateUtils.class)) {

            mockedHibernate.when(HibernateUtils::openSession).thenReturn(session);
            when(session.beginTransaction()).thenReturn(transaction);
            when(session.get(User.class, 1L)).thenReturn(makeUser());

            Product product = makeProduct("iPhone", 999.0, 1); // stock chỉ có 1
            when(productRepo.findById(session, 1L)).thenReturn(product);

            OrderRequestDTO dto = new OrderRequestDTO();
            dto.setUserId(1L);
            dto.setItems(Map.of(1L, 5)); // mua 5, stock chỉ có 1 → không đủ

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.createOrder(dto));

            assertTrue(ex.getMessage().contains("Not enough stock"));
            verify(transaction, never()).commit();
        }
    }

    // ❌ Test 4: Product không tồn tại → throw NotFoundException
    @Test
    @DisplayName("createOrder — product không tồn tại phải throw NotFoundException")
    void createOrder_productNotFound_throwsException() {
        try (MockedStatic<HibernateUtils> mockedHibernate =
                     mockStatic(HibernateUtils.class)) {

            mockedHibernate.when(HibernateUtils::openSession).thenReturn(session);
            when(session.beginTransaction()).thenReturn(transaction);
            when(session.get(User.class, 1L)).thenReturn(makeUser());
            when(productRepo.findById(session, 99L)).thenReturn(null); // product không tồn tại

            OrderRequestDTO dto = new OrderRequestDTO();
            dto.setUserId(1L);
            dto.setItems(Map.of(99L, 1));

            assertThrows(NotFoundException.class,
                    () -> orderService.createOrder(dto));

            verify(transaction, never()).commit();
        }
    }

    // ✅ Test 5: Cancel order → stock được hoàn trả
    @Test
    @DisplayName("updateStatus CANCELLED — stock phải được hoàn trả")
    void updateStatus_cancelled_stockRestored() {
        try (MockedStatic<HibernateUtils> mockedHibernate =
                     mockStatic(HibernateUtils.class)) {

            mockedHibernate.when(HibernateUtils::openSession).thenReturn(session);
            when(session.beginTransaction()).thenReturn(transaction);

            // Tạo order đang PENDING với 1 item
            Product product = makeProduct("iPhone", 999.0, 3); // stock hiện tại = 3
            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setQuantity(2); // đã mua 2 trước đó

            Order order = new Order();
            order.setStatus(OrderStatus.PENDING);
            order.setItems(List.of(item));

            when(session.get(Order.class, 1L)).thenReturn(order);

            // Act
            orderService.updateStatus(1L, OrderStatus.CANCELLED);

            // Assert — stock phải tăng từ 3 → 5 (hoàn lại 2)
            assertEquals(5, product.getStock());
            assertEquals(OrderStatus.CANCELLED, order.getStatus());
            verify(transaction, times(1)).commit();
        }
    }

    // ❌ Test 6: COMPLETED → CANCELLED không được phép
    @Test
    @DisplayName("updateStatus — không thể cancel order đã COMPLETED")
    void updateStatus_cancelCompleted_throwsException() {
        try (MockedStatic<HibernateUtils> mockedHibernate =
                     mockStatic(HibernateUtils.class)) {

            mockedHibernate.when(HibernateUtils::openSession).thenReturn(session);
            when(session.beginTransaction()).thenReturn(transaction);

            Order order = new Order();
            order.setStatus(OrderStatus.COMPLETED); // đã hoàn thành
            order.setItems(new ArrayList<>());

            when(session.get(Order.class, 1L)).thenReturn(order);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.updateStatus(1L, OrderStatus.CANCELLED));

            assertEquals("Cannot cancel a COMPLETED order", ex.getMessage());
            verify(transaction, never()).commit();
        }
    }
}
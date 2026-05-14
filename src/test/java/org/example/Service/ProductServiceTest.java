package org.example.Service;

import org.example.DTO.ProductRequestDTO;
import org.example.Entity.Product;
import org.example.Exception.BusinessException;
import org.example.Repository.ProductRepository;
import org.example.Utils.HibernateUtils;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)         // tích hợp Mockito với JUnit 5
@DisplayName("ProductService Tests")
class ProductServiceTest {

    @Mock
    private ProductRepository productRepo;  // mock — không gọi DB thật

    @Mock
    private Session session;                // mock session

    @Mock
    private Transaction transaction;        // mock transaction

    private ProductService productService;

    @BeforeEach
    void setUp() {
        // Inject mock repo vào service qua constructor
        productService = new ProductService(productRepo);
    }

    // ✅ Test 1: Tạo product thành công
    @Test
    @DisplayName("createProduct — thành công với input hợp lệ")
    void createProduct_success() {
        try (MockedStatic<HibernateUtils> mockedHibernate =
                     mockStatic(HibernateUtils.class)) {

            // Arrange — chuẩn bị mock
            mockedHibernate.when(HibernateUtils::openSession).thenReturn(session);
            when(session.beginTransaction()).thenReturn(transaction);

            ProductRequestDTO dto = new ProductRequestDTO();
            dto.setName("iPhone 15");
            dto.setPrice(999.99);
            dto.setStock(10);

            // Act — gọi method cần test
            assertDoesNotThrow(() -> productService.createProduct(dto));

            // Assert — kiểm tra save() được gọi đúng 1 lần
            verify(productRepo, times(1)).save(eq(session), any(Product.class));
            verify(transaction, times(1)).commit();
        }
    }

    // ❌ Test 2: Tên rỗng → throw exception
    @Test
    @DisplayName("createProduct — tên rỗng phải throw BusinessException")
    void createProduct_emptyName_throwsException() {
        ProductRequestDTO dto = new ProductRequestDTO();
        dto.setName("");        // tên rỗng
        dto.setPrice(999.99);
        dto.setStock(10);

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> productService.createProduct(dto)
        );

        assertEquals("Product name is required!", ex.getMessage());
    }

    // ❌ Test 3: Tên toàn khoảng trắng → throw exception
    @Test
    @DisplayName("createProduct — tên toàn khoảng trắng phải throw BusinessException")
    void createProduct_blankName_throwsException() {
        ProductRequestDTO dto = new ProductRequestDTO();
        dto.setName("   ");    // toàn khoảng trắng
        dto.setPrice(999.99);
        dto.setStock(10);

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> productService.createProduct(dto)
        );

        assertEquals("Product name is required!", ex.getMessage());
    }

    // ❌ Test 4: Giá = 0 → throw exception
    @Test
    @DisplayName("createProduct — giá bằng 0 phải throw BusinessException")
    void createProduct_zeroPice_throwsException() {
        ProductRequestDTO dto = new ProductRequestDTO();
        dto.setName("iPhone 15");
        dto.setPrice(0);       // giá = 0
        dto.setStock(10);

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> productService.createProduct(dto)
        );

        assertEquals("Price must be >0", ex.getMessage());
    }

    // ❌ Test 5: Stock âm → throw exception
    @Test
    @DisplayName("createProduct — stock âm phải throw BusinessException")
    void createProduct_negativeStock_throwsException() {
        ProductRequestDTO dto = new ProductRequestDTO();
        dto.setName("iPhone 15");
        dto.setPrice(999.99);
        dto.setStock(-1);      // stock âm

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> productService.createProduct(dto)
        );

        assertEquals("Stock cannot be negative!", ex.getMessage());
    }
}
package org.example.Service;

import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.criteria.*;
import org.example.DTO.OrderRequestDTO;
import org.example.DTO.OrderSummaryDTO;
import org.example.Entity.*;
import org.example.Entity.Order;
import org.example.Exception.BusinessException;
import org.example.Exception.NotFoundException;
import org.example.Repository.OrderRepository;
import org.example.Repository.ProductRepository;
import org.example.Utils.HibernateUtils;
import org.hibernate.Session;
import org.hibernate.StaleObjectStateException;
import org.hibernate.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;

    public OrderService(){
        this.orderRepo = new OrderRepository(Order.class);
        this.productRepo = new ProductRepository(Product.class);
    }

    public OrderService(OrderRepository orderRepo, ProductRepository productRepo) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
    }

    public void createOrder(OrderRequestDTO dto){
        try(Session session = HibernateUtils.openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                User user = session.get(User.class,dto.getUserId());
                if (user == null){
                    throw new NotFoundException("User not found!");
                }

                Order order = new Order();
                order.setUser(user);
                order.setOrderDate(LocalDateTime.now());
                order.setStatus(OrderStatus.PENDING);

                List<OrderItem> items = new ArrayList<>();
                for (Map.Entry<Long,Integer> entry: dto.getItems().entrySet()){
                    Product product = productRepo.findById(session,entry.getKey());
                    if (product == null){
                        throw new NotFoundException("Product not found: "+entry.getKey());
                    }
                    int quantity = entry.getValue();

                    if (quantity <= 0) {
                        throw new BusinessException("Quantity must be greater than 0!");
                    }

                    if (product.getStock() < quantity){
                        throw new BusinessException(
                                "Not enough stock for: " + product.getName()
                                        + " (available: " + product.getStock()
                                        + ", requested: " + quantity + ")"
                        );
                    }

                    product.setStock(product.getStock()-quantity);

                    OrderItem item = new OrderItem();
                    item.setOrder(order);
                    item.setProduct(product);
                    item.setPrice(product.getPrice());
                    item.setQuantity(quantity);

                    items.add(item);
                }
                order.setItems(items);
                orderRepo.save(session,order);
                tx.commit();

                log.info("Order created — userId: {}, items: {}",
                        dto.getUserId(), dto.getItems().size());
            } catch (OptimisticLockException | StaleObjectStateException e){
                tx.rollback();
                log.warn("Race condition detected while creating order for userId: {}",dto.getUserId());
                throw new BusinessException(
                        "Someone just bought this item. Please try again!"
                );
            }
            catch (BusinessException | NotFoundException e){
                tx.rollback();
                log.warn("Failed to create order: {}", e.getMessage());
                throw e;
            } catch (Exception e){
                tx.rollback();
                log.error("Unexpected error while creating order", e);
                throw e;
            }
        }
    }

    public void updateStatus(Long orderId, OrderStatus newStatus){
        try(Session session = HibernateUtils.openSession()){
            Transaction tx = session.beginTransaction();
            try {
                Order order = session.get(Order.class,orderId);
                if (order == null){
                    throw new NotFoundException("Order not found!");
                }

                //Chỉ cho phép update theo đúng thứ tự: PENDING -> SHIPPED -> COMPLETED/CANCELLED
                switch (newStatus){
                    case SHIPPED:
                        if (order.getStatus() != OrderStatus.PENDING){
                            throw new BusinessException(
                                    "Can only ship a PENDING order. Current status: "+order.getStatus()
                            );
                        }
                        break;
                    case COMPLETED:
                        if (order.getStatus() != OrderStatus.SHIPPED){
                            throw new BusinessException(
                                    "Can only complete a SHIPPED order. Current status: "+order.getStatus()
                            );
                        }
                        break;
                    case CANCELLED:
                        if (order.getStatus() == OrderStatus.COMPLETED){
                            throw new BusinessException(
                                    "Cannot cancel a COMPLETED order"
                            );
                        }
                        break;
                    default:
                        throw new BusinessException("Invalid status transition to: "+newStatus);
                }

                if (newStatus == OrderStatus.CANCELLED){
                    for (OrderItem item : order.getItems()){
                        Product product = item.getProduct();
                        product.setStock(product.getStock()+item.getQuantity());
                    }
                }

                order.setStatus(newStatus);
                tx.commit();

                log.info("Order {} status updated to {}", orderId, newStatus);

            } catch (BusinessException | NotFoundException e){
                tx.rollback();
                log.warn("Failed to update order {}: {}", orderId, e.getMessage());
                throw e;
            } catch (Exception e){
                tx.rollback();
                log.error("Unexpected error while updating order {}", orderId, e);
                throw e;
            }
        }
    }

    public List<OrderSummaryDTO> getOrderWithTotal(Long userId){
        try(Session session = HibernateUtils.openSession()) {
            CriteriaBuilder cb = session.getCriteriaBuilder();
            CriteriaQuery<OrderSummaryDTO> cq = cb.createQuery(OrderSummaryDTO.class);
            Root<Order> root = cq.from(Order.class);
            Join<Order,OrderItem> items = root.join("items");

            Expression<Double> total = cb.sum(
                    cb.prod(items.get("price"),items.get("quantity"))
            );

            cq.select(
                    cb.construct(
                            OrderSummaryDTO.class,
                            root.get("id"),
                            total
                    )
            );

            cq.where(
                    cb.equal(root.get("user").get("id"),userId));

            cq.groupBy(root.get("id"));

            return session.createQuery(cq).getResultList();
        }
    }
}

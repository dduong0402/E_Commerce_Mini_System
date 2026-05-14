package org.example.Repository;

import org.example.Entity.Order;
import org.hibernate.Session;

public class OrderRepository extends GenericRepository<Order> {
    public OrderRepository(Class<Order> clazz) {
        super(clazz);
    }

    @Override
    public void save(Session session, Order entity) {
        super.save(session, entity);
    }
}

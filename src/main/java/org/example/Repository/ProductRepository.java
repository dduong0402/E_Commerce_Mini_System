package org.example.Repository;

import org.example.Entity.Product;
import org.hibernate.Session;

import javax.swing.text.html.parser.Entity;
import java.util.List;

public class ProductRepository extends GenericRepository<Product> {
    public ProductRepository(Class<Product> clazz) {
        super(clazz);
    }

    @Override
    public List<Product> getAll(Session session) {
        return super.getAll(session);
    }

    @Override
    public List<Product> getWithPage(Session session, int page, int size) {
        return super.getWithPage(session, page, size);
    }

    @Override
    public void save(Session session, Product entity) {
        super.save(session, entity);
    }
}

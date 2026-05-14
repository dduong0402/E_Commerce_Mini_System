package org.example.Service;

import org.example.DTO.ProductRequestDTO;
import org.example.Entity.Product;
import org.example.Exception.BusinessException;
import org.example.Repository.ProductRepository;
import org.example.Utils.HibernateUtils;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class ProductService {
    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepo;

    public ProductService(){
        this.productRepo = new ProductRepository(Product.class);
    }

    public ProductService(ProductRepository productRepo) {
        this.productRepo = productRepo;
    }

    public List<Product> getAllProducts(){
        log.debug("Fetching all products");
        try(Session session = HibernateUtils.openSession()) {
            return productRepo.getAll(session);
        }
    }

    public List<Product> getProductWithPage(int page, int size){
        log.debug("Fetching products — page: {}, size: {}", page, size);
        try(Session session = HibernateUtils.openSession()) {
            return productRepo.getWithPage(session,page,size);
        }
    }

    public void createProduct(ProductRequestDTO dto){
        try(Session session = HibernateUtils.openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                Product product = new Product();

                if (dto.getName() == null || dto.getName().isBlank()){
                    throw new BusinessException("Product name is required!");
                }

                if (dto.getPrice() <=0){
                    throw new BusinessException("Price must be >0");
                }

                if (dto.getStock() <0){
                    throw new BusinessException("Stock cannot be negative!");
                }

                product.setName(dto.getName().trim());
                product.setPrice(dto.getPrice());
                product.setStock(dto.getStock());

                productRepo.save(session,product);
                tx.commit();

                log.info("Product created successfully: {}", product.getName());
            }catch (BusinessException e){
                tx.rollback();
                log.warn("Failed to create product: {}", e.getMessage());
                throw e;
            } catch (Exception e){
                tx.rollback();
                log.error("Unexpected error while creating product", e);
                throw e;
            }
        }
    }
}

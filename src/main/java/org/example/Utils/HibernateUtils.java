package org.example.Utils;

import io.github.cdimascio.dotenv.Dotenv;
import org.example.Entity.*;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class HibernateUtils {
    private static final Logger log = LoggerFactory.getLogger(HibernateUtils.class);

    private static final SessionFactory sessionFactory = buildSessionFactory();

    private HibernateUtils() {
        // private constructor để tránh tạo object
    }

    private static SessionFactory buildSessionFactory() {
        try {
            // Đọc file .env từ thư mục gốc project
            Dotenv dotenv = Dotenv.load();

            Configuration configuration = new Configuration();
            configuration.configure("hibernate.cfg.xml");

            // Ghi đè 3 giá trị nhạy cảm bằng biến từ .env
            configuration.setProperty("hibernate.connection.url",
                    dotenv.get("DB_URL"));
            configuration.setProperty("hibernate.connection.username",
                    dotenv.get("DB_USERNAME"));
            configuration.setProperty("hibernate.connection.password",
                    dotenv.get("DB_PASSWORD"));

            // Register entity
            configuration.addAnnotatedClass(User.class);
            configuration.addAnnotatedClass(Order.class);
            configuration.addAnnotatedClass(Product.class);
            configuration.addAnnotatedClass(OrderItem.class);

            log.info("SessionFactory created successfully");
            return configuration.buildSessionFactory();

        } catch (Exception e) {
            log.error("Failed to create SessionFactory", e);
            throw new RuntimeException("Failed to create SessionFactory", e);
        }
    }

    public static Session openSession() {
        return sessionFactory.openSession();
    }

    public static void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
        }
    }

}

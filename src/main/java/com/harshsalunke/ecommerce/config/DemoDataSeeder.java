package com.harshsalunke.ecommerce.config;

import com.harshsalunke.ecommerce.model.Cart;
import com.harshsalunke.ecommerce.model.Category;
import com.harshsalunke.ecommerce.model.Customer;
import com.harshsalunke.ecommerce.model.Product;
import com.harshsalunke.ecommerce.repository.CategoryRepository;
import com.harshsalunke.ecommerce.repository.CustomerRepository;
import com.harshsalunke.ecommerce.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Optional demo data so the Postman collection works immediately.
 * Enable with SEED_DEMO_DATA=true; runs only when the catalog is empty.
 */
@Component
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final boolean seedDemoData;

    public DemoDataSeeder(CategoryRepository categoryRepository,
                          ProductRepository productRepository,
                          CustomerRepository customerRepository,
                          @Value("${app.seed-demo-data:false}") boolean seedDemoData) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.seedDemoData = seedDemoData;
    }

    @Override
    public void run(String... args) {
        if (!seedDemoData || categoryRepository.count() > 0) {
            return;
        }
        Category electronics = categoryRepository.save(
                new Category("Electronics", "Phones, laptops and accessories"));
        Category books = categoryRepository.save(
                new Category("Books", "Fiction and non-fiction"));

        productRepository.save(new Product("PHONE-001", "Smartphone X1",
                "6.5 inch display, 128 GB storage", new BigDecimal("24999.00"),
                25, null, electronics));
        productRepository.save(new Product("LAPTOP-001", "Laptop Pro 14",
                "16 GB RAM, 512 GB SSD", new BigDecimal("74999.00"),
                10, null, electronics));
        productRepository.save(new Product("BOOK-001", "Clean Code",
                "A handbook of agile software craftsmanship", new BigDecimal("499.00"),
                100, null, books));

        Customer customer = new Customer("Harsh Salunke", "harsh@example.com",
                "9876543210", "Thane, Maharashtra");
        customer.setCart(new Cart(customer));
        customerRepository.save(customer);

        log.info("Seeded demo categories, products and customer");
    }
}

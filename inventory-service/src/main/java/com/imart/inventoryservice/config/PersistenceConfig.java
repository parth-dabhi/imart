package com.imart.inventoryservice.config;

import com.imart.inventoryservice.repository.DarkStoreRepository;
import com.imart.inventoryservice.repository.ProductRepository;
import com.imart.inventoryservice.repository.StockRepository;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@Configuration
@EnableJpaRepositories(basePackageClasses = {DarkStoreRepository.class, StockRepository.class})
@EnableMongoRepositories(basePackageClasses = {ProductRepository.class})
public class PersistenceConfig {
}

package com.imart.cartservice.repository;

import com.imart.cartservice.entity.Cart;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CartRepository extends MongoRepository<Cart, String> {
    // userId is the _id, so findById(userId) is all we need
}

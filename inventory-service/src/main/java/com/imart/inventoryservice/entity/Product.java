package com.imart.inventoryservice.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.index.Indexed;

import java.math.BigDecimal;

@Document(collection = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    private String id;

    @Field("name")
    private String name;

    @Field("description")
    private String description;

    @Indexed
    @Field("category")
    private String category;

    @Field("image_url")
    private String imageUrl;

    @Field("price")
    private BigDecimal price;

    // kg | litre | piece
    @Field("unit")
    private String unit;
}

package com.imart.orderservice.temporal.activity;

import com.imart.orderservice.kafka.event.OrderInitiateEvent;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

import java.util.List;
import java.util.UUID;

@ActivityInterface
public interface InventoryActivity {

    @ActivityMethod
    void reserveStock(List<OrderInitiateEvent.OrderItem> items, String darkStoreId);

    @ActivityMethod
    void releaseStock(List<OrderInitiateEvent.OrderItem> items, String darkStoreId);

    @ActivityMethod
    void commitStock(List<OrderInitiateEvent.OrderItem> items, String darkStoreId);
}

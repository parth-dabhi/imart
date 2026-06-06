package com.imart.cartservice.config;

import com.imart.cartservice.exception.OutOfStockException;
import com.imart.cartservice.exception.CartNotFoundException;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.stereotype.Component;

@Component
public class FeignErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defaultDecoder = new Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        return switch (response.status()) {
            case 404 -> new CartNotFoundException("Resource not found via Inventory Service");
            case 409 -> new OutOfStockException("Stock conflict from Inventory Service");
            default  -> defaultDecoder.decode(methodKey, response);
        };
    }
}

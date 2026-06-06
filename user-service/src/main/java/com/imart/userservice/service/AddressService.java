package com.imart.userservice.service;

import com.imart.userservice.dto.AddressRequest;
import com.imart.userservice.dto.AddressResponse;

import java.util.List;
import java.util.UUID;

public interface AddressService {
    AddressResponse addAddress(UUID userId, AddressRequest addressRequest);
    List<AddressResponse> getAddressesByUserId(UUID userId);
    AddressResponse getAddressById(UUID id);
    AddressResponse updateAddress(UUID id, AddressRequest addressRequest);
    void deleteAddress(UUID id);
    AddressResponse setDefaultAddress(UUID userId, UUID addressId);
}

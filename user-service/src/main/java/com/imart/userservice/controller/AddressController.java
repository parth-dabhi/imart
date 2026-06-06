package com.imart.userservice.controller;

import com.imart.userservice.dto.AddressRequest;
import com.imart.userservice.dto.AddressResponse;
import com.imart.userservice.service.AddressService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users/{userId}/addresses")
@RequiredArgsConstructor
@Slf4j
public class AddressController {

    private final AddressService addressService;

    @PostMapping
    public ResponseEntity<AddressResponse> addAddress(@PathVariable UUID userId, @Valid @RequestBody AddressRequest addressRequest) {
        log.info("addAddress request received for user={}", userId);
        log.debug("Address request - label={}, city={}, isDefault={}", addressRequest.label(), addressRequest.city(), addressRequest.isDefault());
        try {
            AddressResponse addressResponse = addressService.addAddress(userId, addressRequest);
            log.info("addAddress - saved id={}", addressResponse.id());
            return new ResponseEntity<>(addressResponse, HttpStatus.CREATED);
        } catch (Exception ex) {
            log.error("addAddress - error for user={}", userId, ex);
            throw ex;
        }
    }

    @GetMapping
    public ResponseEntity<List<AddressResponse>> getAddressesByUserId(@PathVariable UUID userId) {
        log.info("getAddresses request for user={}", userId);
        try {
            List<AddressResponse> addresses = addressService.getAddressesByUserId(userId);
            log.info("getAddresses - count={}", addresses.size());
            return ResponseEntity.ok(addresses);
        } catch (Exception ex) {
            log.error("getAddresses - error for user={}", userId, ex);
            throw ex;
        }
    }

    @GetMapping("/{addressId}")
    public ResponseEntity<AddressResponse> getAddressById(@PathVariable UUID addressId) {
        log.info("getAddress request id={}", addressId);
        try {
            AddressResponse addressResponse = addressService.getAddressById(addressId);
            log.info("getAddress - found id={}", addressId);
            return ResponseEntity.ok(addressResponse);
        } catch (Exception ex) {
            log.error("getAddress - error id={}", addressId, ex);
            throw ex;
        }
    }

    @PutMapping("/{addressId}")
    public ResponseEntity<AddressResponse> updateAddress(@PathVariable UUID addressId, @Valid @RequestBody AddressRequest addressRequest) {
        log.info("updateAddress request id={}", addressId);
        log.debug("Address update - label={}, city={}, isDefault={}", addressRequest.label(), addressRequest.city(), addressRequest.isDefault());
        try {
            AddressResponse addressResponse = addressService.updateAddress(addressId, addressRequest);
            log.info("updateAddress - updated id={}", addressId);
            return ResponseEntity.ok(addressResponse);
        } catch (Exception ex) {
            log.error("updateAddress - error id={}", addressId, ex);
            throw ex;
        }
    }

    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> deleteAddress(@PathVariable UUID addressId) {
        log.info("deleteAddress request id={}", addressId);
        try {
            addressService.deleteAddress(addressId);
            log.info("deleteAddress - deleted id={}", addressId);
            return ResponseEntity.noContent().build();
        } catch (Exception ex) {
            log.error("deleteAddress - error id={}", addressId, ex);
            throw ex;
        }
    }

    @PatchMapping("/{addressId}/default")
    public ResponseEntity<AddressResponse> setDefaultAddress(@PathVariable UUID userId, @PathVariable UUID addressId) {
        log.info("setDefaultAddress request user={}, address={}", userId, addressId);
        try {
            AddressResponse addressResponse = addressService.setDefaultAddress(userId, addressId);
            log.info("setDefaultAddress - done address={}", addressId);
            return ResponseEntity.ok(addressResponse);
        } catch (Exception ex) {
            log.error("setDefaultAddress - error user={}, address={}", userId, addressId, ex);
            throw ex;
        }
    }
}

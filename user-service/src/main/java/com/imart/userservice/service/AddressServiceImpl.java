package com.imart.userservice.service;

import com.imart.userservice.dto.AddressRequest;
import com.imart.userservice.dto.AddressResponse;
import com.imart.userservice.entity.Address;
import com.imart.userservice.exception.ResourceNotFoundException;
import com.imart.userservice.repository.AddressRepository;
import com.imart.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public AddressResponse addAddress(UUID userId, AddressRequest addressRequest) {
        log.info("addAddress - user={}", userId);
        log.debug("Address request details - label={}, city={}, isDefault={}", addressRequest.label(), addressRequest.city(), addressRequest.isDefault());
        
        try {
            if (!userRepository.existsById(userId)) {
                log.warn("User not found with ID: {}", userId);
                throw new ResourceNotFoundException("User not found with id: " + userId);
            }
            // user exists

            if (Boolean.TRUE.equals(addressRequest.isDefault())) {
                log.info("Setting default address for user={}", userId);
                addressRepository.resetDefaultAddresses(userId);
            }

            Address address = Address.builder()
                    .userId(userId)
                    .label(addressRequest.label())
                    .addressLine(addressRequest.addressLine())
                    .city(addressRequest.city())
                    .pincode(addressRequest.pincode())
                    .latitude(addressRequest.latitude())
                    .longitude(addressRequest.longitude())
                    .isDefault(addressRequest.isDefault() != null ? addressRequest.isDefault() : false)
                    .build();
            
            Address savedAddress = addressRepository.save(address);
            log.info("addAddress - saved id={}", savedAddress.getId());

            return mapToResponse(savedAddress);
        } catch (ResourceNotFoundException ex) {
            log.error("addAddress - resource not found for user={}", userId);
            throw ex;
        } catch (Exception ex) {
            log.error("addAddress - unexpected error for user={}", userId, ex);
            throw ex;
        }
    }

    @Override
    public List<AddressResponse> getAddressesByUserId(UUID userId) {
        log.info("getAddresses - user={}", userId);
        try {
            List<AddressResponse> addresses = addressRepository.findByUserId(userId).stream()
                    .map(this::mapToResponse)
                    .collect(Collectors.toList());
            log.info("getAddresses - count={}", addresses.size());
            return addresses;
        } catch (Exception ex) {
            log.error("getAddresses - error for user={}", userId, ex);
            throw ex;
        }
    }

    @Override
    public AddressResponse getAddressById(UUID id) {
        log.info("getAddress - id={}", id);
        try {
            Address address = addressRepository.findById(id)
                    .orElseThrow(() -> {
                        log.warn("Address not found with ID: {}", id);
                        return new ResourceNotFoundException("Address not found with id: " + id);
                    });
            log.info("getAddress - found id={}", id);
            return mapToResponse(address);
        } catch (ResourceNotFoundException ex) {
            log.error("getAddress - resource not found id={}", id);
            throw ex;
        } catch (Exception ex) {
            log.error("getAddress - error id={}", id, ex);
            throw ex;
        }
    }

    @Override
    @Transactional
    public AddressResponse updateAddress(UUID id, AddressRequest addressRequest) {
        log.info("updateAddress - id={}", id);
        log.debug("Update request - label={}, city={}, isDefault={}", addressRequest.label(), addressRequest.city(), addressRequest.isDefault());
        
        try {
            Address address = addressRepository.findById(id)
                    .orElseThrow(() -> {
                        log.warn("Address not found with ID: {}", id);
                        return new ResourceNotFoundException("Address not found with id: " + id);
                    });
            // address found

            if (Boolean.TRUE.equals(addressRequest.isDefault()) && !Boolean.TRUE.equals(address.getIsDefault())) {
                log.info("Setting default address for user={}", address.getUserId());
                addressRepository.resetDefaultAddresses(address.getUserId());
            }

            address.setLabel(addressRequest.label());
            address.setAddressLine(addressRequest.addressLine());
            address.setCity(addressRequest.city());
            address.setPincode(addressRequest.pincode());
            address.setLatitude(addressRequest.latitude());
            address.setLongitude(addressRequest.longitude());
            address.setIsDefault(addressRequest.isDefault() != null ? addressRequest.isDefault() : address.getIsDefault());

            Address updatedAddress = addressRepository.save(address);
            log.info("updateAddress - updated id={}", id);

            return mapToResponse(updatedAddress);
        } catch (ResourceNotFoundException ex) {
            log.error("updateAddress - resource not found id={}", id);
            throw ex;
        } catch (Exception ex) {
            log.error("updateAddress - error id={}", id, ex);
            throw ex;
        }
    }

    @Override
    @Transactional
    public void deleteAddress(UUID id) {
        log.info("deleteAddress - id={}", id);
        try {
            if (!addressRepository.existsById(id)) {
                log.warn("deleteAddress - not found id={}", id);
                throw new ResourceNotFoundException("Address not found with id: " + id);
            }
            addressRepository.deleteById(id);
            log.info("deleteAddress - deleted id={}", id);
        } catch (ResourceNotFoundException ex) {
            log.error("deleteAddress - resource not found id={}", id);
            throw ex;
        } catch (Exception ex) {
            log.error("deleteAddress - error id={}", id, ex);
            throw ex;
        }
    }

    @Override
    @Transactional
    public AddressResponse setDefaultAddress(UUID userId, UUID addressId) {
        log.info("setDefaultAddress - user={}, address={}", userId, addressId);
        
        try {
            Address address = addressRepository.findById(addressId)
                    .orElseThrow(() -> {
                        log.warn("Address not found with ID: {}", addressId);
                        return new ResourceNotFoundException("Address not found with id: " + addressId);
                    });
            // address found

            if (!address.getUserId().equals(userId)) {
                log.warn("setDefaultAddress - ownership validation failed addressUserId={}, requestUserId={}", address.getUserId(), userId);
                throw new IllegalArgumentException("Address does not belong to user");
            }
            log.info("Resetting previous default for user={}", userId);
            addressRepository.resetDefaultAddresses(userId);

            address.setIsDefault(true);

            Address updatedAddress = addressRepository.save(address);
            log.info("setDefaultAddress - done addressId={}", addressId);

            return mapToResponse(updatedAddress);
        } catch (ResourceNotFoundException ex) {
            log.error("setDefaultAddress - resource not found user={}, address={}", userId, addressId);
            throw ex;
        } catch (IllegalArgumentException ex) {
            log.error("setDefaultAddress - invalid ownership user={}, address={}", userId, addressId);
            throw ex;
        } catch (Exception ex) {
            log.error("setDefaultAddress - error user={}, address={}", userId, addressId, ex);
            throw ex;
        }
    }

    private AddressResponse mapToResponse(Address address) {
        log.debug("Mapping Address to response id={}", address.getId());
        return new AddressResponse(
                address.getId(),
                address.getUserId(),
                address.getLabel(),
                address.getAddressLine(),
                address.getCity(),
                address.getPincode(),
                address.getLatitude(),
                address.getLongitude(),
                address.getIsDefault(),
                address.getCreatedAt()
        );
    }
}

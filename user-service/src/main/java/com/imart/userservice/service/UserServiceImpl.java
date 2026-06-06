package com.imart.userservice.service;

import com.imart.userservice.dto.UserRequest;
import com.imart.userservice.dto.UserResponse;
import com.imart.userservice.entity.User;
import com.imart.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// ...existing imports...

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserResponse createUser(UserRequest userRequest) {
        log.info("createUser - starting");
        log.debug("User request details - name={}, phone={}", userRequest.name(), userRequest.phone());
        
        try {
            String encodedPassword = passwordEncoder.encode(userRequest.password());
            log.debug("Password encoded for user (masked)");
            
            User user = User.builder()
                    .name(userRequest.name())
                    .email(userRequest.email())
                    .phone(userRequest.phone())
                    .passwordHash(encodedPassword)
                    .build();
            
            User savedUser = userRepository.save(user);
            log.info("User saved to database - ID: {}", savedUser.getId());

            UserResponse response = mapToResponse(savedUser);
            log.info("createUser - completed - ID: {}", response.id());
            return response;
        } catch (Exception ex) {
            log.error("Error occurred during user creation", ex);
            throw ex;
        }
    }

    private UserResponse mapToResponse(User user) {
        log.debug("Mapping User to response id={}", user.getId());
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}

package com.imart.userservice.controller;

import com.imart.userservice.dto.UserRequest;
import com.imart.userservice.dto.UserResponse;
import com.imart.userservice.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserService userService;

    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody UserRequest userRequest) {
        log.info("createUser request received");
        log.debug("User creation request - name={}, phone={}", userRequest.name(), userRequest.phone());
        try {
            UserResponse userResponse = userService.createUser(userRequest);
            log.info("createUser - created id={}", userResponse.id());
            return new ResponseEntity<>(userResponse, HttpStatus.CREATED);
        } catch (Exception ex) {
            log.error("createUser - error", ex);
            throw ex;
        }
    }
}

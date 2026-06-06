package com.imart.userservice.service;

import com.imart.userservice.dto.UserRequest;
import com.imart.userservice.dto.UserResponse;

import java.util.List;
import java.util.UUID;

public interface UserService {
    UserResponse createUser(UserRequest userRequest);
}

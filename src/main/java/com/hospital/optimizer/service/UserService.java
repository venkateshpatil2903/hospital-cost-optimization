package com.hospital.optimizer.service;

import com.hospital.optimizer.dto.UserRegistrationDTO;
import com.hospital.optimizer.entity.User;
import java.util.List;

public interface UserService {
    User register(UserRegistrationDTO dto);
    User findByUsername(String username);
    List<User> getAllUsers();
    long countUsers();
}

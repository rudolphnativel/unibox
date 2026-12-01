package com.unibox.auth.service;

import com.unibox.auth.dto.response.UserResponse;
import com.unibox.auth.exception.UserNotFoundException;
import com.unibox.auth.mapper.UserMapper;
import com.unibox.auth.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(UUID id) {
        return userRepository
                .findById(id)
                .map(userMapper::toResponse)
                .orElseThrow(UserNotFoundException::new);
    }
}

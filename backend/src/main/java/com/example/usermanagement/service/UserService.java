package com.example.usermanagement.service;

import com.example.usermanagement.dto.request.UserPatchRequestDto;
import com.example.usermanagement.dto.request.UserRequestDto;
import com.example.usermanagement.dto.response.PagedResponse;
import com.example.usermanagement.dto.response.UserResponseDto;

/**
 * Service contract for user management operations.
 */
public interface UserService {

    UserResponseDto createUser(UserRequestDto requestDto);

    PagedResponse<UserResponseDto> getAllUsers(int page, int size, String sortBy, String sortDir, String search);

    UserResponseDto getUserById(Long id);

    UserResponseDto updateUser(Long id, UserRequestDto requestDto);

    UserResponseDto patchUser(Long id, UserPatchRequestDto patchDto);

    void deleteUser(Long id);
}

package com.example.usermanagement.service.impl;

import com.example.usermanagement.dto.request.UserPatchRequestDto;
import com.example.usermanagement.dto.request.UserRequestDto;
import com.example.usermanagement.dto.response.PagedResponse;
import com.example.usermanagement.dto.response.UserResponseDto;
import com.example.usermanagement.entity.User;
import com.example.usermanagement.exception.DuplicateResourceException;
import com.example.usermanagement.exception.ResourceNotFoundException;
import com.example.usermanagement.mapper.UserMapper;
import com.example.usermanagement.repository.RefreshTokenRepository;
import com.example.usermanagement.repository.UserRepository;
import com.example.usermanagement.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.Set;

/**
 * Default implementation of {@link UserService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "name", "age", "email", "mobileNumber", "gender", "createdAt", "updatedAt"
    );

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserResponseDto createUser(UserRequestDto requestDto) {
        String normalizedEmail = normalizeEmail(requestDto.getEmail());
        String mobileNumber = requestDto.getMobileNumber().trim();

        validateUniquenessForCreate(normalizedEmail, mobileNumber);

        User user = userMapper.toEntity(requestDto);
        user.setEmail(normalizedEmail);
        user.setMobileNumber(mobileNumber);
        user.setPassword(passwordEncoder.encode(requestDto.getPassword()));

        User savedUser = userRepository.save(user);
        log.info("Registered new user with id={} and email={}", savedUser.getId(), savedUser.getEmail());
        return userMapper.toResponseDto(savedUser);
    }

    @Override
    public PagedResponse<UserResponseDto> getAllUsers(
            int page,
            int size,
            String sortBy,
            String sortDir,
            String search
    ) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        Page<User> users = StringUtils.hasText(search)
                ? userRepository.findAll(buildSearchSpecification(search), pageable)
                : userRepository.findAll(pageable);

        return PagedResponse.from(users.map(userMapper::toResponseDto));
    }

    @Override
    public UserResponseDto getUserById(Long id) {
        User user = findUserOrThrow(id);
        return userMapper.toResponseDto(user);
    }

    @Override
    @Transactional
    public UserResponseDto updateUser(Long id, UserRequestDto requestDto) {
        User existingUser = findUserOrThrow(id);

        String normalizedEmail = normalizeEmail(requestDto.getEmail());
        String mobileNumber = requestDto.getMobileNumber().trim();
        validateUniquenessForUpdate(id, normalizedEmail, mobileNumber);

        userMapper.updateEntityFromDto(requestDto, existingUser);
        existingUser.setEmail(normalizedEmail);
        existingUser.setMobileNumber(mobileNumber);
        existingUser.setPassword(passwordEncoder.encode(requestDto.getPassword()));

        User updatedUser = userRepository.save(existingUser);
        log.info("Fully updated user with id={}", updatedUser.getId());
        return userMapper.toResponseDto(updatedUser);
    }

    @Override
    @Transactional
    public UserResponseDto patchUser(Long id, UserPatchRequestDto patchDto) {
        User existingUser = findUserOrThrow(id);

        if (patchDto.getEmail() != null) {
            String normalizedEmail = normalizeEmail(patchDto.getEmail());
            if (userRepository.existsByEmailAndIdNot(normalizedEmail, id)) {
                throw new DuplicateResourceException("User", "email", normalizedEmail);
            }
            patchDto.setEmail(normalizedEmail);
        }

        if (patchDto.getMobileNumber() != null) {
            String mobileNumber = patchDto.getMobileNumber().trim();
            if (userRepository.existsByMobileNumberAndIdNot(mobileNumber, id)) {
                throw new DuplicateResourceException("User", "mobileNumber", mobileNumber);
            }
            patchDto.setMobileNumber(mobileNumber);
        }

        userMapper.patchEntityFromDto(patchDto, existingUser);

        if (patchDto.getPassword() != null) {
            existingUser.setPassword(passwordEncoder.encode(patchDto.getPassword()));
        }

        User updatedUser = userRepository.save(existingUser);
        log.info("Partially updated user with id={}", updatedUser.getId());
        return userMapper.toResponseDto(updatedUser);
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        User user = findUserOrThrow(id);
        refreshTokenRepository.deleteAllByUserId(id);
        userRepository.delete(user);
        log.info("Deleted user with id={}", id);
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
    }

    private void validateUniquenessForCreate(String email, String mobileNumber) {
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("User", "email", email);
        }
        if (userRepository.existsByMobileNumber(mobileNumber)) {
            throw new DuplicateResourceException("User", "mobileNumber", mobileNumber);
        }
    }

    private void validateUniquenessForUpdate(Long id, String email, String mobileNumber) {
        if (userRepository.existsByEmailAndIdNot(email, id)) {
            throw new DuplicateResourceException("User", "email", email);
        }
        if (userRepository.existsByMobileNumberAndIdNot(mobileNumber, id)) {
            throw new DuplicateResourceException("User", "mobileNumber", mobileNumber);
        }
    }

    private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
        if (page < 0) {
            throw new IllegalArgumentException("Page index must not be negative");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Invalid sortBy field '" + sortBy + "'. Allowed fields: " + ALLOWED_SORT_FIELDS
            );
        }

        Sort.Direction direction;
        if ("asc".equalsIgnoreCase(sortDir)) {
            direction = Sort.Direction.ASC;
        } else if ("desc".equalsIgnoreCase(sortDir)) {
            direction = Sort.Direction.DESC;
        } else {
            throw new IllegalArgumentException("Invalid sortDir '" + sortDir + "'. Must be 'asc' or 'desc'");
        }

        return PageRequest.of(page, size, Sort.by(direction, sortBy));
    }

    private Specification<User> buildSearchSpecification(String search) {
        String escaped = search.trim()
                .toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        String pattern = "%" + escaped + "%";

        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), pattern, '\\'),
                cb.like(cb.lower(root.get("email")), pattern, '\\')
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}

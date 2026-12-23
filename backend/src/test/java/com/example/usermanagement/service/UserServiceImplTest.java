package com.example.usermanagement.service;

import com.example.usermanagement.dto.request.UserPatchRequestDto;
import com.example.usermanagement.dto.request.UserRequestDto;
import com.example.usermanagement.dto.response.PagedResponse;
import com.example.usermanagement.dto.response.UserResponseDto;
import com.example.usermanagement.entity.User;
import com.example.usermanagement.enums.Gender;
import com.example.usermanagement.exception.DuplicateResourceException;
import com.example.usermanagement.exception.ResourceNotFoundException;
import com.example.usermanagement.mapper.UserMapper;
import com.example.usermanagement.repository.RefreshTokenRepository;
import com.example.usermanagement.repository.UserRepository;
import com.example.usermanagement.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    private UserRequestDto requestDto;
    private User userEntity;
    private UserResponseDto responseDto;

    @BeforeEach
    void setUp() {
        requestDto = UserRequestDto.builder()
                .name("Aarav Sharma")
                .age(28)
                .address("221B Baker Street, Bengaluru")
                .mobileNumber("9876543210")
                .email("Aarav.Sharma@Example.com")
                .password("Secure@123")
                .gender(Gender.MALE)
                .hobbies(List.of("Reading", "Cycling"))
                .build();

        userEntity = User.builder()
                .id(1L)
                .name("Aarav Sharma")
                .age(28)
                .address("221B Baker Street, Bengaluru")
                .mobileNumber("9876543210")
                .email("aarav.sharma@example.com")
                .password("$2a$10$encodedHash")
                .gender(Gender.MALE)
                .hobbies(new ArrayList<>(List.of("Reading", "Cycling")))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        responseDto = UserResponseDto.builder()
                .id(1L)
                .name("Aarav Sharma")
                .age(28)
                .address("221B Baker Street, Bengaluru")
                .mobileNumber("9876543210")
                .email("aarav.sharma@example.com")
                .gender(Gender.MALE)
                .hobbies(List.of("Reading", "Cycling"))
                .createdAt(userEntity.getCreatedAt())
                .updatedAt(userEntity.getUpdatedAt())
                .build();
    }

    @Test
    @DisplayName("createUser normalizes email, hashes password, and returns UserResponseDto")
    void createUser_Success() {
        when(userRepository.existsByEmail("aarav.sharma@example.com")).thenReturn(false);
        when(userRepository.existsByMobileNumber("9876543210")).thenReturn(false);
        when(userMapper.toEntity(requestDto)).thenReturn(new User());
        when(passwordEncoder.encode("Secure@123")).thenReturn("$2a$10$encodedHash");
        when(userRepository.save(any(User.class))).thenReturn(userEntity);
        when(userMapper.toResponseDto(userEntity)).thenReturn(responseDto);

        UserResponseDto result = userService.createUser(requestDto);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getEmail()).isEqualTo("aarav.sharma@example.com");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getEmail()).isEqualTo("aarav.sharma@example.com");
        assertThat(userCaptor.getValue().getPassword()).isEqualTo("$2a$10$encodedHash");
    }

    @Test
    @DisplayName("createUser throws DuplicateResourceException when email already exists")
    void createUser_DuplicateEmail() {
        when(userRepository.existsByEmail("aarav.sharma@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(requestDto))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("email");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("createUser throws DuplicateResourceException when mobile number already exists")
    void createUser_DuplicateMobile() {
        when(userRepository.existsByEmail("aarav.sharma@example.com")).thenReturn(false);
        when(userRepository.existsByMobileNumber("9876543210")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(requestDto))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("mobileNumber");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("getAllUsers returns paginated response with metadata")
    void getAllUsers_Success() {
        Page<User> userPage = new PageImpl<>(List.of(userEntity));
        when(userRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(userPage);
        when(userMapper.toResponseDto(userEntity)).thenReturn(responseDto);

        PagedResponse<UserResponseDto> result = userService.getAllUsers(0, 10, "id", "asc", "aarav");

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getPageNumber()).isZero();
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.isLast()).isTrue();
    }

    @Test
    @DisplayName("getAllUsers rejects invalid sortBy field")
    void getAllUsers_InvalidSortBy() {
        assertThatThrownBy(() -> userService.getAllUsers(0, 10, "password", "asc", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid sortBy field");
    }

    @Test
    @DisplayName("getUserById returns user when present")
    void getUserById_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(userEntity));
        when(userMapper.toResponseDto(userEntity)).thenReturn(responseDto);

        UserResponseDto result = userService.getUserById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Aarav Sharma");
    }

    @Test
    @DisplayName("getUserById throws ResourceNotFoundException when user does not exist")
    void getUserById_NotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("updateUser updates fields, encodes password, and returns updated user")
    void updateUser_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(userEntity));
        when(userRepository.existsByEmailAndIdNot("aarav.sharma@example.com", 1L)).thenReturn(false);
        when(userRepository.existsByMobileNumberAndIdNot("9876543210", 1L)).thenReturn(false);
        when(passwordEncoder.encode("Secure@123")).thenReturn("$2a$10$newHash");
        when(userRepository.save(userEntity)).thenReturn(userEntity);
        when(userMapper.toResponseDto(userEntity)).thenReturn(responseDto);

        UserResponseDto result = userService.updateUser(1L, requestDto);

        assertThat(result).isNotNull();
        verify(userMapper).updateEntityFromDto(requestDto, userEntity);
        assertThat(userEntity.getPassword()).isEqualTo("$2a$10$newHash");
    }

    @Test
    @DisplayName("patchUser updates only provided fields and leaves password untouched when null")
    void patchUser_WithoutPassword() {
        UserPatchRequestDto patchDto = UserPatchRequestDto.builder()
                .name("Aarav Updated")
                .age(30)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(userEntity));
        when(userRepository.save(userEntity)).thenReturn(userEntity);
        when(userMapper.toResponseDto(userEntity)).thenReturn(responseDto);

        userService.patchUser(1L, patchDto);

        verify(userMapper).patchEntityFromDto(patchDto, userEntity);
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).existsByEmailAndIdNot(any(), eq(1L));
    }

    @Test
    @DisplayName("patchUser throws DuplicateResourceException when new email belongs to another user")
    void patchUser_DuplicateEmail() {
        UserPatchRequestDto patchDto = UserPatchRequestDto.builder()
                .email("taken@example.com")
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(userEntity));
        when(userRepository.existsByEmailAndIdNot("taken@example.com", 1L)).thenReturn(true);

        assertThatThrownBy(() -> userService.patchUser(1L, patchDto))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("email");
    }

    @Test
    @DisplayName("deleteUser deletes refresh tokens and removes user when found")
    void deleteUser_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(userEntity));

        userService.deleteUser(1L);

        verify(refreshTokenRepository).deleteAllByUserId(1L);
        verify(userRepository).delete(userEntity);
    }

    @Test
    @DisplayName("deleteUser throws ResourceNotFoundException when user does not exist")
    void deleteUser_NotFound() {
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.deleteUser(404L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

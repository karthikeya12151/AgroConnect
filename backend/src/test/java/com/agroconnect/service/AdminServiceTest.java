
package com.agroconnect.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.agroconnect.dto.UserResponse;
import com.agroconnect.entity.Role;
import com.agroconnect.entity.User;
import com.agroconnect.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdminService adminService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setFullName("Test Farmer");
        user.setEmail("farmer@test.com");
        user.setPhone("9876543210");
        user.setRole(Role.FARMER);
        user.setEnabled(true);
        user.setCreatedAt(LocalDateTime.now());
    }

    @Test
    void getAllUsers_shouldReturnAllUsers() {

        when(userRepository.findAll())
                .thenReturn(List.of(user));

        List<UserResponse> result = adminService.getAllUsers();

        assertEquals(1, result.size());
        assertEquals("Test Farmer", result.get(0).getFullName());
        assertEquals("farmer@test.com", result.get(0).getEmail());

        verify(userRepository).findAll();
    }

    @Test
    void getUserById_shouldReturnUser() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        UserResponse result = adminService.getUserById(1L);

        assertEquals(1L, result.getId());
        assertEquals(Role.FARMER, result.getRole());
        assertTrue(result.isEnabled());
    }

    @Test
    void getUserById_shouldThrowExceptionWhenUserNotFound() {

        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> adminService.getUserById(99L)
        );
    }

    @Test
    void updateUserStatus_shouldEnableUser() {

        user.setEnabled(false);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(userRepository.save(user))
                .thenReturn(user);

        UserResponse result =
                adminService.updateUserStatus(1L, true);

        assertTrue(result.isEnabled());
        verify(userRepository).save(user);
    }

    @Test
    void updateUserStatus_shouldDisableUser() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(userRepository.save(user))
                .thenReturn(user);

        UserResponse result =
                adminService.updateUserStatus(1L, false);

        assertFalse(result.isEnabled());
        verify(userRepository).save(user);
    }

    @Test
    void deleteUser_shouldDeleteUser() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        adminService.deleteUser(1L);

        verify(userRepository).delete(user);
    }
}

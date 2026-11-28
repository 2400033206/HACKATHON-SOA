package com.spendwise.auth.service;

import com.spendwise.auth.dto.AuthResponse;
import com.spendwise.auth.dto.RegisterRequest;
import com.spendwise.auth.dto.UserDto;
import com.spendwise.auth.entity.Role;
import com.spendwise.auth.entity.User;
import com.spendwise.auth.repository.AuditLogRepository;
import com.spendwise.auth.repository.UserRepository;
import com.spendwise.auth.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    @Test
    void publicRegistrationAlwaysCreatesAnEmployee() {
        when(passwordEncoder.encode("Password123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });
        when(jwtUtil.generateToken(1L, "new.user@example.com", "EMPLOYEE", "Engineering"))
                .thenReturn("test-token");

        AuthResponse response = authService.register(registerRequest("SYSTEM_ADMIN"));

        assertEquals("EMPLOYEE", response.getRole());
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals(Role.EMPLOYEE, userCaptor.getValue().getRole());
    }

    @Test
    void adminUserCreationUsesTheRequestedRole() {
        when(passwordEncoder.encode("Password123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(2L);
            return user;
        });

        UserDto created = authService.createUser(registerRequest("MANAGER"));

        assertEquals("MANAGER", created.getRole());
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals(Role.MANAGER, userCaptor.getValue().getRole());
    }

    private RegisterRequest registerRequest(String role) {
        RegisterRequest request = new RegisterRequest();
        request.setEmployeeId("EMP100");
        request.setFirstName("Test");
        request.setLastName("User");
        request.setEmail("new.user@example.com");
        request.setPassword("Password123");
        request.setDepartment("Engineering");
        request.setRole(role);
        return request;
    }
}

package com.bluemoon.service;

import com.bluemoon.entity.ResidentEntity;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.ResidentRepository;
import com.bluemoon.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResidentScopeTest {

    @Mock private UserRepository userRepository;
    @Mock private ResidentRepository residentRepository;

    private ResidentScope scope;

    @BeforeEach
    void setUp() {
        scope = new ResidentScope(userRepository, residentRepository);
    }

    @Test
    void of_linkedAccount_returnsResidentAndHousehold() {
        UserEntity user = new UserEntity();
        user.setResidentId(5);
        ResidentEntity resident = new ResidentEntity();
        resident.setId(5);
        resident.setHouseholdId(3);
        when(userRepository.findByUsername("cudan")).thenReturn(Optional.of(user));
        when(residentRepository.findById(5)).thenReturn(Optional.of(resident));

        ResidentScope.Scope result = scope.of("cudan");

        assertEquals(5, result.residentId());
        assertEquals(3, result.householdId());
    }

    @Test
    void of_accountWithoutResident_throws400() {
        when(userRepository.findByUsername("cudan")).thenReturn(Optional.of(new UserEntity()));

        BusinessException ex = assertThrows(BusinessException.class, () -> scope.of("cudan"));
        assertEquals("VALIDATION_ERROR", ex.getCode());
    }

    @Test
    void of_unknownUser_throws404() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> scope.of("ghost"));
    }

    @Test
    void isResident_checksRoleAuthority() {
        var resident = new UsernamePasswordAuthenticationToken("a", null, List.of(new SimpleGrantedAuthority("ROLE_RESIDENT")));
        var manager = new UsernamePasswordAuthenticationToken("b", null, List.of(new SimpleGrantedAuthority("ROLE_MANAGER")));

        assertTrue(ResidentScope.isResident(resident));
        assertFalse(ResidentScope.isResident(manager));
        assertFalse(ResidentScope.isResident(null));
    }
}

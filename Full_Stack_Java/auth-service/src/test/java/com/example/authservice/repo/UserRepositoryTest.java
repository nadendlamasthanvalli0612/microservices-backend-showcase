package com.example.authservice.repo;

import com.example.authservice.entities.User;
import com.swa.proj3commonmodule.security.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = "javers.enabled=false")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void findByUsernameReturnsPersistedUserWithRoles() {
        User user = new User();
        user.setUsername("candidate@example.com");
        user.setPassword("encoded");
        user.setRoles(Set.of(UserRole.ROLE_CANDIDATE));
        userRepository.saveAndFlush(user);

        Optional<User> result = userRepository.findByUsername("candidate@example.com");

        assertTrue(result.isPresent());
        assertEquals("candidate@example.com", result.get().getUsername());
        assertTrue(result.get().getRoles().contains(UserRole.ROLE_CANDIDATE));
    }

    @Test
    void findByUsernameReturnsEmptyForMissingUser() {
        assertTrue(userRepository.findByUsername("missing@example.com").isEmpty());
    }
}

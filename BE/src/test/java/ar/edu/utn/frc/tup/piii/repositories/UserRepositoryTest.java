package ar.edu.utn.frc.tup.piii.repositories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.annotation.DirtiesContext;

@DataJpaTest
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private UserEntity newUser(String username) {
        return UserEntity.builder()
                .username(username)
                .passwordHash("$2a$10$hashedvalue")
                .build();
    }

    @Test
    void savesUserAndAutoPopulatesCreatedAt() {
        UserEntity saved = userRepository.save(newUser("ash"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void findsAndChecksExistenceByUsername() {
        userRepository.save(newUser("misty"));

        assertThat(userRepository.findByUsername("misty")).isPresent();
        assertThat(userRepository.findByUsername("brock")).isEmpty();
        assertThat(userRepository.existsByUsername("misty")).isTrue();
        assertThat(userRepository.existsByUsername("brock")).isFalse();
    }

    @Test
    @DirtiesContext
    void rejectsDuplicateUsername() {
        userRepository.save(newUser("gary"));

        assertThatThrownBy(() -> userRepository.saveAndFlush(newUser("gary")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}

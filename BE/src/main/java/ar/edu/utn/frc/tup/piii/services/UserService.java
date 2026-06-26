package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.users.UpdateUsernameRequest;
import ar.edu.utn.frc.tup.piii.dtos.users.UserResponse;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import ar.edu.utn.frc.tup.piii.services.exceptions.UsernameAlreadyTakenException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public UserResponse updateUsername(UserEntity currentUser, UpdateUsernameRequest request) {
        String newUsername = request.getUsername();
        if (userRepository.existsByUsername(newUsername)) {
            throw new UsernameAlreadyTakenException(newUsername);
        }
        currentUser.setUsername(newUsername);
        UserEntity saved = userRepository.save(currentUser);
        return UserResponse.builder()
                .id(saved.getId())
                .username(saved.getUsername())
                .build();
    }
}

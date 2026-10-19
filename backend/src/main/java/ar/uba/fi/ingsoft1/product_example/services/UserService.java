package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.model.user.UserCredentials;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidPasswordException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidTokenException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.session.RefreshDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.session.TokenDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserUpdateDTO;
import java.util.Optional;
import org.springframework.security.core.userdetails.UserDetailsService;

public interface UserService extends UserDetailsService {

    Optional<UserDTO> findByUsernameAsUserDTO(String username);

    Optional<UserDTO> findByIdentifierAsUserDTO(String identifier);

    UserDTO createUserAsUserDTO(UserCreateDTO data) throws DuplicateEntityException;

    TokenDTO loginUser(UserCredentials data) throws UserNotFoundException, InvalidPasswordException;

    TokenDTO createUserAndLogin(UserCreateDTO data) throws DuplicateEntityException;

    UserDTO updateUserAsUserDTO(String username, UserUpdateDTO data)
            throws UserNotFoundException, DuplicateEntityException;

    void deleteUser(String username) throws UserNotFoundException;

    TokenDTO refresh(RefreshDTO data) throws InvalidTokenException;

    TokenDTO resetPasswordAndLogin(String token, String password) throws InvalidTokenException;

    void requestPasswordReset(String email) throws UserNotFoundException;
}

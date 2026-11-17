package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserCredentials;
import ar.uba.fi.ingsoft1.product_example.model.user.UserStatus;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidPasswordException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidTokenException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.PasswordReuseException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.session.RefreshDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.session.TokenDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.AdminUserDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserUpdateDTO;
import java.util.List;
import java.util.Optional;
import org.springframework.security.core.userdetails.UserDetailsService;

public interface UserService extends UserDetailsService {

    User findById(Long id) throws UserNotFoundException;

    Optional<User> findByUsername(String username);

    Long getUserIdByUsername(String username) throws UserNotFoundException;

    /**
     * Finds the user id by the given identifier. The identifier can be either the username or the email.
     */
    Long getUserIdByIdentifier(String identifier) throws UserNotFoundException;

    Optional<UserDTO> findByUsernameAsUserDTO(String username);

    Optional<UserDTO> findByIdAsUserDTO(Long userId);

    Optional<UserDTO> findByIdentifierAsUserDTO(String identifier);

    List<AdminUserDTO> findAllUsersForAdmin();

    void updateUserStatus(String username, UserStatus status, String actingUsername)
            throws UserNotFoundException, ConflictException;

    UserDTO createUserAsUserDTO(UserCreateDTO data) throws DuplicateEntityException;

    TokenDTO loginUser(UserCredentials data) throws UserNotFoundException, InvalidPasswordException;

    TokenDTO createUserAndLogin(UserCreateDTO data) throws DuplicateEntityException;

    UserDTO updateUserAsUserDTO(Long userId, UserUpdateDTO data) throws UserNotFoundException, DuplicateEntityException;

    void deleteUser(Long userId) throws UserNotFoundException, ConflictException;

    TokenDTO refresh(RefreshDTO data) throws InvalidTokenException;

    TokenDTO resetPasswordAndLogin(String token, String password) throws InvalidTokenException, PasswordReuseException;

    void requestPasswordReset(String email) throws UserNotFoundException;
}

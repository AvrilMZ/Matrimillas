package ar.uba.fi.ingsoft1.product_example.model.user;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.session.RefreshToken;
import ar.uba.fi.ingsoft1.product_example.model.session.RefreshTokenService;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidPasswordException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidTokenException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.session.RefreshDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.session.TokenDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserUpdateDTO;
import jakarta.validation.constraints.NotNull;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService implements UserDetailsService {

    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;

    @Autowired
    UserService(
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            UserRepository userRepository,
            RefreshTokenService refreshTokenService) {
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    @NullMarked
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return findByUsername(username).orElseThrow(() -> new UsernameNotFoundException(username));
    }

    // FIXME: do NOT return User
    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<User> findByIdentifier(String identifier) {
        String normalizedIdentifier = identifier.trim();
        if (normalizedIdentifier.contains("@")) {
            return userRepository.findByEmail(normalizedIdentifier);
        }
        return userRepository.findByUsername(normalizedIdentifier);
    }

    @NotNull
    public User createUser(UserCreateDTO data) throws DuplicateEntityException {
        if (userRepository.findByUsername(data.username()).isPresent())
            throw new DuplicateEntityException(data.username());
        if (userRepository.findByEmail(data.email()).isPresent()) throw new DuplicateEntityException(data.email());

        var user = new User(
                data.username(),
                data.displayName(),
                data.email(),
                passwordEncoder.encode(data.password()),
                UserRole.USER);
        userRepository.save(user);
        return user;
    }

    public TokenDTO loginUser(UserCredentials data) throws UserNotFoundException, InvalidPasswordException {
        User user = userRepository
                .findByUsername(data.username())
                .orElseThrow(() -> new UserNotFoundException(data.username()));
        if (!passwordEncoder.matches(data.password(), user.getPassword())) throw new InvalidPasswordException();
        return generateTokens(user);
    }

    public TokenDTO createUserAndLogin(UserCreateDTO data) throws DuplicateEntityException {
        User user = createUser(data);
        return generateTokens(user);
    }

    public void deleteUser(String username) throws UserNotFoundException {
        User user = userRepository.findByUsername(username).orElseThrow(() -> new UserNotFoundException(username));
        refreshTokenService.deleteFor(user);
        userRepository.delete(user);
    }

    public TokenDTO refresh(RefreshDTO data) throws InvalidTokenException {
        return refreshTokenService
                .findByValue(data.refreshToken())
                .map(RefreshToken::getUser)
                .map(this::generateTokens)
                .orElseThrow(InvalidTokenException::new);
    }

    public User updateUser(String username, UserUpdateDTO data) throws UserNotFoundException, DuplicateEntityException {
        User user = userRepository.findByUsername(username).orElseThrow(() -> new UserNotFoundException(username));

        if (data.email().isPresent()) {
            String email = data.email().get();
            if (!user.getEmail().equals(email) && userRepository.existsByEmail(email))
                throw new DuplicateEntityException(email);
        }

        data.displayName().ifPresent(user::setDisplayName);
        data.email().ifPresent(user::setEmail);
        return userRepository.save(user);
    }

    private TokenDTO generateTokens(User user) {
        String accessToken = jwtService.createToken(new JwtUserDetails(user.getUsername(), user.getRole()));
        RefreshToken refreshToken = refreshTokenService.createFor(user);
        return new TokenDTO(accessToken, refreshToken.getValue());
    }
}

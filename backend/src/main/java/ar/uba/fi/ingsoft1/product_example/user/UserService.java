package ar.uba.fi.ingsoft1.product_example.user;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.refresh_token.RefreshToken;
import ar.uba.fi.ingsoft1.product_example.user.refresh_token.RefreshTokenService;
import jakarta.validation.constraints.NotNull;
import java.util.Optional;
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

    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;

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
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return findByUsername(username);
    }

    public User findByUsername(String username) {
        return userRepository.findByUsername(username).orElseThrow(() -> {
            var msg = String.format("Username '%s' not found", username);
            return new UsernameNotFoundException(msg);
        });
    }

    public Optional<User> findByIdentifier(String identifier) {
        String normalizedIdentifier = identifier.trim();
        if (normalizedIdentifier.contains("@")) {
            return userRepository.findByEmail(normalizedIdentifier);
        }
        return userRepository.findByUsername(normalizedIdentifier);
    }

    @NotNull
    TokenDTO createUser(UserCreateDTO data) throws DuplicateEntityException {
        if (userRepository.findByUsername(data.username()).isPresent())
            throw new DuplicateEntityException(data.username());
        if (userRepository.findByEmail(data.email()).isPresent()) throw new DuplicateEntityException(data.email());

        var user = data.asUser(passwordEncoder::encode);
        userRepository.save(user);
        return generateTokens(user);
    }

    Optional<TokenDTO> loginUser(UserCredentials data) {
        Optional<User> maybeUser = userRepository.findByUsername(data.username());
        return maybeUser
                .filter(user -> passwordEncoder.matches(data.password(), user.getPassword()))
                .map(this::generateTokens);
    }

    void deleteUser(String username) {
        Optional<User> maybeUser = userRepository.findByUsername(username);
        if (maybeUser.isPresent()) {
            User user = maybeUser.get();
            refreshTokenService.deleteFor(user);
            userRepository.delete(user);
        }
    }

    Optional<TokenDTO> refresh(RefreshDTO data) {
        return refreshTokenService
                .findByValue(data.refreshToken())
                .map(RefreshToken::user)
                .map(this::generateTokens);
    }

    UserDTO updateUser(String username, UserUpdateDTO data) throws NoSuchEntityException, DuplicateEntityException {
        User user = userRepository.findByUsername(username).orElseThrow(() -> new NoSuchEntityException(username));

        if (data.email().isPresent()) {
            String email = data.email().get();
            if (!user.getEmail().equals(email) && userRepository.existsByEmail(email))
                throw new DuplicateEntityException(email);
        }

        data.displayName().ifPresent(user::setDisplayName);
        data.email().ifPresent(user::setEmail);
        userRepository.save(user);
        return new UserDTO(user);
    }

    Optional<UserDTO> getUser(String username) {
        return userRepository.findByUsername(username).map(UserDTO::new);
    }

    Optional<PublicUserDTO> getPublicUser(String username) {
        return userRepository.findByUsername(username).map(PublicUserDTO::new);
    }

    private @NotNull TokenDTO generateTokens(User user) {
        String accessToken = jwtService.createToken(new JwtUserDetails(user.getUsername(), user.getRole()));
        RefreshToken refreshToken = refreshTokenService.createFor(user);
        return new TokenDTO(accessToken, refreshToken.value());
    }
}

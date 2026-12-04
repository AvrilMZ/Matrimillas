package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.ValidationPatterns;
import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtTokenException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.session.RefreshToken;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserCredentials;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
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
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class UserServiceImpl implements UserService {

    private final PasswordResetMailService passwordResetMailService;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;

    private final GroupDissolutionService groupDissolutionService;

    @Autowired
    UserServiceImpl(
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            UserRepository userRepository,
            GroupMemberRepository groupMemberRepository,
            RefreshTokenService refreshTokenService,
            PasswordResetMailService passwordResetMailService,
            GroupDissolutionService groupDissolutionService) {
        this.passwordResetMailService = passwordResetMailService;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.refreshTokenService = refreshTokenService;
        this.groupDissolutionService = groupDissolutionService;
    }

    @Override
    public Long getUserIdByUsername(String username) throws UserNotFoundException {
        return userRepository
                .findByUsernameAndDeletedAtIsNull(username)
                .map(User::getId)
                .orElseThrow(() -> new UserNotFoundException(username));
    }

    @Override
    public Long getUserIdByIdentifier(String identifier) throws UserNotFoundException {
        return findByIdentifier(identifier).map(User::getId).orElseThrow(() -> new UserNotFoundException(identifier));
    }

    @Override
    public User findById(Long id) throws UserNotFoundException {
        return userRepository.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    @Override
    @NullMarked
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return findByUsername(username).orElseThrow(() -> new UsernameNotFoundException(username));
    }

    @Override
    public Optional<UserDTO> findByUsernameAsUserDTO(String username) {
        return findByUsername(username).map(this::toUserDTO);
    }

    @Override
    public Optional<UserDTO> findByIdAsUserDTO(Long userId) {
        return userRepository.findByIdAndDeletedAtIsNull(userId).map(this::toUserDTO);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsernameAndDeletedAtIsNull(username);
    }

    @Override
    public Optional<UserDTO> findByIdentifierAsUserDTO(String identifier) {
        return findByIdentifier(identifier).map(this::toUserDTO);
    }

    @Override
    public List<AdminUserDTO> findAllUsersForAdmin() {
        return userRepository.findAllByDeletedAtIsNull(Sort.by(Sort.Direction.ASC, "username")).stream()
                .map(AdminUserDTO::new)
                .toList();
    }

    @Override
    public void updateUserStatus(String username, UserStatus status, String actingUsername)
            throws UserNotFoundException, ConflictException {
        User user = userRepository
                .findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UserNotFoundException(username));
        if (username.equals(actingUsername) && status != UserStatus.ACTIVE) {
            throw new ConflictException("No podés suspender tu propia cuenta.");
        }

        if (status == UserStatus.ACTIVE) {
            user.reactivate();
        } else {
            user.suspend();
        }
    }

    Optional<User> findByIdentifier(String identifier) {
        String normalizedIdentifier = identifier.trim();
        if (normalizedIdentifier.contains("@")) {
            return userRepository.findByEmailAndDeletedAtIsNull(normalizedIdentifier);
        }
        return userRepository.findByUsernameAndDeletedAtIsNull(normalizedIdentifier);
    }

    @Override
    public UserDTO createUserAsUserDTO(UserCreateDTO data) throws DuplicateEntityException {
        return toUserDTO(createUser(data));
    }

    @NotNull
    User createUser(UserCreateDTO data) throws DuplicateEntityException {
        if (userRepository.findByUsernameAndDeletedAtIsNull(data.username()).isPresent())
            throw new DuplicateEntityException(data.username());
        if (userRepository.findByEmailAndDeletedAtIsNull(data.email()).isPresent())
            throw new DuplicateEntityException(data.email());

        var user = new User(
                data.username(),
                data.displayName(),
                data.email(),
                passwordEncoder.encode(data.password()),
                UserRole.USER,
                data.birthDate());
        userRepository.save(user);
        return user;
    }

    @Override
    public TokenDTO loginUser(UserCredentials data) throws UserNotFoundException, InvalidPasswordException {
        User user = userRepository
                .findByUsernameAndDeletedAtIsNull(data.username())
                .orElseThrow(() -> new UserNotFoundException(data.username()));
        if (!user.isEnabled()) {
            throw new InvalidPasswordException(
                    "Tu cuenta está suspendida. Contactá al administrador de la plataforma.");
        }
        if (!passwordEncoder.matches(data.password(), user.getPassword())) throw new InvalidPasswordException();
        return generateTokens(user);
    }

    @Override
    public TokenDTO createUserAndLogin(UserCreateDTO data) throws DuplicateEntityException {
        User user = createUser(data);
        return generateTokens(user);
    }

    @Override
    public void deleteUser(Long userId) throws UserNotFoundException, ConflictException {
        User user = findById(userId);

        List<GroupMember> activeMemberships = groupMemberRepository.findByUserIdAndActiveTrue(userId);
        for (GroupMember membership : activeMemberships) {
            if (membership.getGroup().isDissolved()) {
                continue;
            }
            if (membership.isAdmin()
                    && groupMemberRepository.countByGroupIdAndActiveTrue(
                                    membership.getGroup().getId())
                            > 1) {
                throw new ConflictException(
                        "You must transfer ownership or dissolve the groups you administer before deleting your account");
            }
        }

        for (GroupMember membership : activeMemberships) {
            if (membership.getGroup().isDissolved()) {
                membership.leave();
                continue;
            }
            if (groupMemberRepository.countByGroupIdAndActiveTrue(
                            membership.getGroup().getId())
                    <= 1) {
                groupDissolutionService.dissolveGroup(membership.getGroup().getId());
            } else {
                membership.leave();
            }
        }
        if (!activeMemberships.isEmpty()) {
            groupMemberRepository.saveAll(activeMemberships);
        }

        refreshTokenService.deleteFor(user);
        user.markDeleted("deleted-user-" + userId, "deleted-" + userId + "@deleted.invalid");
        userRepository.save(user);
    }

    @Override
    public TokenDTO refresh(RefreshDTO data) throws InvalidTokenException {
        return refreshTokenService
                .findByValue(data.refreshToken())
                .map(RefreshToken::getUser)
                .filter(User::isEnabled)
                .map(this::generateTokens)
                .orElseThrow(InvalidTokenException::new);
    }

    @Override
    public UserDTO updateUserAsUserDTO(Long userId, UserUpdateDTO data)
            throws UserNotFoundException, DuplicateEntityException {
        return toUserDTO(updateUser(userId, data));
    }

    private UserDTO toUserDTO(User user) {
        return new UserDTO(user, groupMemberRepository.sumBalancesByUserId(user.getId()));
    }

    User updateUser(Long userId, UserUpdateDTO data) throws UserNotFoundException, DuplicateEntityException {
        User user = findById(userId);

        if (data.email().isPresent()) {
            String email = data.email().get();
            if (!user.getEmail().equals(email) && userRepository.existsByEmailAndDeletedAtIsNull(email))
                throw new DuplicateEntityException(email);
        }

        data.displayName().ifPresent(user::setDisplayName);
        data.email().ifPresent(user::setEmail);
        return userRepository.save(user);
    }

    private TokenDTO generateTokens(User user) {
        String accessToken =
                jwtService.createToken(new JwtUserDetails(user.getId(), user.getUsername(), user.getRole()));
        RefreshToken refreshToken = refreshTokenService.createFor(user);
        return new TokenDTO(accessToken, refreshToken.getValue());
    }

    @Override
    public TokenDTO resetPasswordAndLogin(
            @NotBlank(message = "Token must not be empty") String token,
            @NotBlank(message = "Password must not be empty")
                    @Size(min = 6, max = 50, message = "Password must be between 6 and 50 characters")
                    @Pattern(
                            regexp = ValidationPatterns.PASSWORD,
                            message = "Password must contain uppercase, lowercase, number, and one of: *, $, _")
                    String password)
            throws InvalidTokenException, PasswordReuseException {

        JwtUserDetails userDetails;
        try {
            userDetails = jwtService.extractVerifiedUserDetails(token);
        } catch (JwtTokenException e) {
            throw new InvalidTokenException();
        }

        User user = userRepository
                .findByUsernameAndDeletedAtIsNull(userDetails.username())
                .filter(User::isEnabled)
                .orElseThrow(InvalidTokenException::new);

        if (passwordEncoder.matches(password, user.getPassword())) {
            throw new PasswordReuseException();
        }

        user.setPassword(passwordEncoder.encode(password));
        userRepository.save(user);

        refreshTokenService.deleteFor(user);

        return generateTokens(user);
    }

    @Override
    public void requestPasswordReset(
            @NotBlank(message = "Email must not be empty") @Email(message = "Invalid email format") String email)
            throws UserNotFoundException {

        Optional<User> userOptional = userRepository.findByEmailAndDeletedAtIsNull(email.trim());
        if (userOptional.isEmpty()) {
            throw new UserNotFoundException(email);
        }

        User user = userOptional.get();

        String resetToken =
                jwtService.createToken(new JwtUserDetails(user.getId(), user.getUsername(), user.getRole()));

        passwordResetMailService.sendResetPasswordMail(user.getEmail(), resetToken);
    }
}

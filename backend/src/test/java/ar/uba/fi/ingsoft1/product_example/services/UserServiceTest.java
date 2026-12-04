package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.session.RefreshToken;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.model.user.UserStatus;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidPasswordException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidTokenException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.PasswordReuseException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.session.TokenDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserLoginDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserUpdateDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class UserServiceTest {

    private UserServiceImpl userService;
    private UserRepository userRepository;
    private GroupMemberRepository groupMemberRepository;
    private PasswordResetMailService passwordResetMailService;
    private JwtService jwtService;
    private RefreshTokenService refreshTokenService;
    private GroupDissolutionService groupDissolutionService;
    private User defaultUser;

    private static final String USERNAME = "user";
    private static final String PASSWORD = "password";
    private static final String DISPLAY_NAME = "My Real Name";
    private static final String EMAIL = "user@example.com";
    private static final Long USER_ID = 1L;
    private static final LocalDate BIRTH_DATE = LocalDate.of(2000, 5, 17);

    @BeforeEach
    void setup() {
        var passwordEncoder = new BCryptPasswordEncoder();
        var passwordHash = passwordEncoder.encode(PASSWORD);
        defaultUser = new User(USERNAME, DISPLAY_NAME, EMAIL, passwordHash, UserRole.USER, null);

        userRepository = mock(UserRepository.class);
        groupMemberRepository = mock(GroupMemberRepository.class);
        when(userRepository.findByUsernameAndDeletedAtIsNull(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByEmailAndDeletedAtIsNull(anyString())).thenReturn(Optional.empty());

        when(userRepository.findByUsernameAndDeletedAtIsNull(USERNAME)).thenReturn(Optional.of(defaultUser));
        when(userRepository.findByEmailAndDeletedAtIsNull(EMAIL)).thenReturn(Optional.of(defaultUser));
        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID)).thenReturn(Optional.of(defaultUser));
        when(groupMemberRepository.findByUserIdAndActiveTrue(USER_ID)).thenReturn(List.of());

        var key = "0".repeat(64);
        jwtService = new JwtService(key, 3600000L);
        passwordResetMailService = mock(PasswordResetMailService.class);

        groupDissolutionService = mock(GroupDissolutionService.class);
        refreshTokenService = mock(RefreshTokenService.class);
        RefreshToken mockRefreshToken = mock(RefreshToken.class);
        when(mockRefreshToken.getValue()).thenReturn("dummy-refresh-token");
        when(refreshTokenService.createFor(any(User.class))).thenReturn(mockRefreshToken);

        userService = new UserServiceImpl(
                jwtService,
                passwordEncoder,
                userRepository,
                groupMemberRepository,
                refreshTokenService,
                passwordResetMailService,
                groupDissolutionService);
    }

    /* ====== LOGIN TESTS - SCRUM-45 ====== */

    @Test
    void loginUser() throws Exception {
        var response = userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD));
        assertNotNull(response);
        assertEquals("dummy-refresh-token", response.refreshToken());
    }

    @Test
    void loginWithWrongPassword() {
        assertThrows(
                InvalidPasswordException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD + "_wrong")));
    }

    @Test
    void loginNonexistentUser() {
        assertThrows(
                UserNotFoundException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME + "_wrong", PASSWORD)));
    }

    @Test
    void loginWithSuspendedAccountReturnsReason() {
        defaultUser.suspend();

        var exception = assertThrows(
                InvalidPasswordException.class, () -> userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD)));

        assertEquals("Tu cuenta está suspendida. Contactá al administrador de la plataforma.", exception.getMessage());
    }

    @Test
    void updateUserStatusSuspendsAndReactivatesAccount() throws Exception {
        userService.updateUserStatus(USERNAME, UserStatus.SUSPENDED, "superadmin");
        assertEquals(UserStatus.SUSPENDED, defaultUser.getStatus());

        userService.updateUserStatus(USERNAME, UserStatus.ACTIVE, "superadmin");
        assertEquals(UserStatus.ACTIVE, defaultUser.getStatus());
    }

    @Test
    void updateUserStatusRejectsSuspendingActingUser() {
        var exception = assertThrows(
                ConflictException.class, () -> userService.updateUserStatus(USERNAME, UserStatus.SUSPENDED, USERNAME));

        assertEquals("No podés suspender tu propia cuenta.", exception.getMessage());
        assertEquals(UserStatus.ACTIVE, defaultUser.getStatus());
    }

    @Test
    void loadUserByUsernameOfNonexistentUser() {
        assertThrows(UsernameNotFoundException.class, () -> userService.loadUserByUsername(USERNAME + "_wrong"));
    }

    /* ====== USER REGISTRATION TESTS - SCRUM-44 ====== */

    @Test
    void createUserSavesNewUser() throws Exception {
        var response = userService.createUser(
                new UserCreateDTO("new_user", DISPLAY_NAME, "new_user@example.com", PASSWORD, BIRTH_DATE));

        assertNotNull(response);
        ArgumentCaptor<User> createdUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(createdUser.capture());
        assertEquals(UserRole.USER, createdUser.getValue().getRole());
        assertEquals(BIRTH_DATE, createdUser.getValue().getBirthDate());
    }

    @Test
    void createUserThatAlreadyExists() {
        assertThrows(
                DuplicateEntityException.class,
                () -> userService.createUser(
                        new UserCreateDTO(USERNAME, DISPLAY_NAME, "brand_new@example.com", PASSWORD, BIRTH_DATE)));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void createUserWithExistingEmail() {
        assertThrows(
                DuplicateEntityException.class,
                () -> userService.createUser(
                        new UserCreateDTO("brand_new_user", DISPLAY_NAME, EMAIL, PASSWORD, BIRTH_DATE)));
        verify(userRepository, never()).save(any(User.class));
    }

    /* ====== USER DELETION TESTS - SCRUM-53 ====== */

    @Test
    void deleteUserMarksTheAccountAsDeletedAndAnonymizesItsCredentials() throws Exception {
        userService.deleteUser(USER_ID);

        ArgumentCaptor<User> deletedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(deletedUser.capture());
        verify(userRepository, never()).delete(any(User.class));

        User user = deletedUser.getValue();
        assertEquals(UserStatus.DELETED, user.getStatus());
        assertEquals("deleted-user-" + USER_ID, user.getUsername());
        assertEquals("deleted-" + USER_ID + "@deleted.invalid", user.getEmail());
        assertNotNull(user.getDeletedAt());
        assertFalse(user.isEnabled());
    }

    @Test
    void deleteUserDropsItsRefreshTokens() throws Exception {
        userService.deleteUser(USER_ID);

        verify(refreshTokenService).deleteFor(any(User.class));
    }

    @Test
    void deleteUserWhoAdministersAGroupWithOtherMembersIsRejected() {
        Group group = new Group("Group", defaultUser);
        ReflectionTestUtils.setField(group, "id", 99L);
        GroupMember adminMembership = group.addMember(defaultUser, GroupRole.ADMIN);
        when(groupMemberRepository.findByUserIdAndActiveTrue(USER_ID)).thenReturn(List.of(adminMembership));
        when(groupMemberRepository.countByGroupIdAndActiveTrue(99L)).thenReturn(2L);

        assertThrows(ConflictException.class, () -> userService.deleteUser(USER_ID));

        assertEquals(UserStatus.ACTIVE, defaultUser.getStatus());
        assertEquals(USERNAME, defaultUser.getUsername());
        verify(refreshTokenService, never()).deleteFor(any(User.class));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void deleteUserWhoIsOnlyMemberAdminDissolvesGroupAndDeletesAccount() throws Exception {
        Group group = new Group("Group", defaultUser);
        ReflectionTestUtils.setField(group, "id", 99L);
        GroupMember adminMembership = group.addMember(defaultUser, GroupRole.ADMIN);
        when(groupMemberRepository.findByUserIdAndActiveTrue(USER_ID)).thenReturn(List.of(adminMembership));
        when(groupMemberRepository.countByGroupIdAndActiveTrue(99L)).thenReturn(1L);

        userService.deleteUser(USER_ID);

        verify(groupDissolutionService).dissolveGroup(99L);
        ArgumentCaptor<User> deletedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(deletedUser.capture());
        assertEquals(UserStatus.DELETED, deletedUser.getValue().getStatus());
    }

    @Test
    void deleteUserDeactivatesTheirNonAdminGroupMemberships() throws Exception {
        User otherUser = new User("other", "Other", "other@example.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(otherUser, "id", 2L);
        Group group = new Group("Group", otherUser);
        ReflectionTestUtils.setField(group, "id", 99L);
        GroupMember membership = group.addMember(defaultUser, GroupRole.MEMBER);
        group.addMember(otherUser, GroupRole.ADMIN);
        when(groupMemberRepository.findByUserIdAndActiveTrue(USER_ID)).thenReturn(List.of(membership));
        when(groupMemberRepository.countByGroupIdAndActiveTrue(99L)).thenReturn(2L);

        userService.deleteUser(USER_ID);

        assertFalse(membership.isActive());
        verify(groupMemberRepository).saveAll(List.of(membership));
        verify(groupDissolutionService, never()).dissolveGroup(99L);
    }

    @Test
    void deleteNonexistentUserFails() {
        assertThrows(UserNotFoundException.class, () -> userService.deleteUser(USER_ID + 1));

        verify(userRepository, never()).delete(any(User.class));
        verify(userRepository, never()).save(any(User.class));
    }

    /* ====== PROFILE UPDATE TESTS - SCRUM-55 ====== */

    @Test
    void updateUserChangesDisplayName() throws Exception {
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        User updated = userService.updateUser(USER_ID, new UserUpdateDTO(Optional.of("New Name"), Optional.empty()));

        assertEquals("New Name", updated.getDisplayName());
        assertEquals(EMAIL, updated.getEmail());
    }

    @Test
    void updateUserChangesEmail() throws Exception {
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        User updated =
                userService.updateUser(USER_ID, new UserUpdateDTO(Optional.empty(), Optional.of("new@example.com")));

        assertEquals("new@example.com", updated.getEmail());
        assertEquals(DISPLAY_NAME, updated.getDisplayName());
    }

    @Test
    void updateUserWithEmailTakenByAnotherUserFails() {
        when(userRepository.existsByEmailAndDeletedAtIsNull("taken@example.com"))
                .thenReturn(true);

        assertThrows(
                DuplicateEntityException.class,
                () -> userService.updateUser(
                        USER_ID, new UserUpdateDTO(Optional.empty(), Optional.of("taken@example.com"))));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateNonexistentUserFails() {
        assertThrows(
                UserNotFoundException.class,
                () -> userService.updateUser(
                        USER_ID + 1, new UserUpdateDTO(Optional.of("New Name"), Optional.empty())));

        verify(userRepository, never()).save(any(User.class));
    }

    /* ====== USER CHANGE PASSWORD - SCRUM-54 ====== */

    @Test
    void requestPasswordReset_existingUser_sendsEmail() throws UserNotFoundException {
        userService.requestPasswordReset(EMAIL);

        verify(passwordResetMailService).sendResetPasswordMail(eq(EMAIL), anyString());
    }

    @Test
    void requestPasswordReset_nonExistingUser_throwsException() throws UserNotFoundException {
        assertThrows(UserNotFoundException.class, () -> userService.requestPasswordReset("nonexistent@example.com"));

        verify(passwordResetMailService, never()).sendResetPasswordMail(anyString(), anyString());
    }

    @Test
    void resetPasswordAndLogin_validToken_updatesPasswordAndReturnsTokens()
            throws InvalidTokenException, PasswordReuseException {
        String token = jwtService.createToken(new JwtUserDetails(USER_ID, USERNAME, UserRole.USER));

        TokenDTO tokens = userService.resetPasswordAndLogin(token, "NewPassword123$");

        assertNotNull(tokens);
        verify(userRepository).save(any(User.class));
        verify(refreshTokenService).deleteFor(any(User.class));
    }

    @Test
    void resetPasswordAndLogin_currentPassword_throwsPasswordReuseException() {
        String token = jwtService.createToken(new JwtUserDetails(USER_ID, USERNAME, UserRole.USER));

        assertThrows(PasswordReuseException.class, () -> userService.resetPasswordAndLogin(token, PASSWORD));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void resetPasswordAndLogin_invalidToken_throwsInvalidTokenException() {
        assertThrows(
                InvalidTokenException.class,
                () -> userService.resetPasswordAndLogin("invalid.token.here", "NewPassword123$"));
    }

    @Test
    void resetPasswordAndLogin_userNotFoundInDb_throwsInvalidTokenException() {
        String token = jwtService.createToken(new JwtUserDetails(99L, "ghost_user", UserRole.USER));

        assertThrows(InvalidTokenException.class, () -> userService.resetPasswordAndLogin(token, "NewPassword123$"));
    }
}

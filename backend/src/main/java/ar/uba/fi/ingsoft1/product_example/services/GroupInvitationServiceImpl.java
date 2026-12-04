package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupInvitation;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.InvitationNoLongerValidException;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.InvitationDetailsDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupInvitationRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class GroupInvitationServiceImpl implements GroupInvitationService {

    private final GroupInvitationRepository invitationRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final InvitationMailService mailService;
    private final UserService userService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.invitation.expiration:PT168H}")
    private Duration invitationExpiration;

    @Override
    public InvitationDetailsDTO getInvitationDetails(String token)
            throws UserNotFoundException, NoSuchEntityException, InvitationNoLongerValidException, ConflictException {
        GroupInvitation invitation = findValidInvitation(token);
        if (invitation.getGroup().isDissolved()) {
            throw new ConflictException("The group is dissolved");
        }
        return new InvitationDetailsDTO(
                invitation.getGroup().getName(),
                invitation.getInviterUser().getUser().username());
    }

    @Override
    public void acceptInvitation(String token, Long authenticatedUserId)
            throws UserNotFoundException, NoSuchEntityException, InvitationNoLongerValidException,
                    MissingPermissionsException, ConflictException {
        GroupInvitation invitation = findValidInvitationForUpdate(token);
        if (invitation.getGroup().isDissolved()) {
            throw new ConflictException("The group is dissolved");
        }
        User authenticatedUser = userService.findById(authenticatedUserId);

        var canAccept = invitation.isOpenInvite() || invitation.getInvitedUser().equals(authenticatedUser);
        if (!canAccept) {
            throw new MissingPermissionsException("The invitation does not correspond to the authenticated user");
        }

        var existingMember = groupMemberRepository.findByGroupIdAndUserId(
                invitation.getGroup().getId(), authenticatedUserId);
        if (existingMember.isPresent()) {
            GroupMember member = existingMember.get();
            if (member.isActive()) {
                throw new ConflictException("The user already belongs to the group");
            }
            member.reactivate(GroupRole.MEMBER);
            groupMemberRepository.save(member);
        } else {
            groupMemberRepository.save(new GroupMember(invitation.getGroup(), authenticatedUser, GroupRole.MEMBER));
        }
        invitation.accept(Instant.now());
    }

    @Override
    public void createInvite(GroupMember inviterUser, User invitedUser) throws ConflictException {
        Instant now = Instant.now();
        if (invitationRepository.existsPendingInvitation(inviterUser.getGroup().getId(), invitedUser.getId(), now)) {
            throw new ConflictException("There is already an active invitation for the user");
        }

        byte[] randomToken = new byte[32];
        secureRandom.nextBytes(randomToken);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomToken);
        String tokenHash = hashToken(rawToken);
        invitationRepository.save(
                new GroupInvitation(inviterUser, invitedUser, tokenHash, now.plus(invitationExpiration)));
        mailService.sendInvitation(
                invitedUser.getEmail(), inviterUser.getGroup().getName(), rawToken);
    }

    private GroupInvitation findValidInvitation(String rawToken)
            throws NoSuchEntityException, InvitationNoLongerValidException {
        String tokenHash = hashToken(rawToken);
        GroupInvitation invitation = invitationRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() -> new NoSuchEntityException(tokenHash, "Invitation not found"));
        validatePending(invitation);
        return invitation;
    }

    private GroupInvitation findValidInvitationForUpdate(String rawToken)
            throws NoSuchEntityException, InvitationNoLongerValidException {
        String tokenHash = hashToken(rawToken);
        GroupInvitation invitation = invitationRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new NoSuchEntityException(tokenHash, "Invitation not found"));
        validatePending(invitation);
        return invitation;
    }

    private void validatePending(GroupInvitation invitation) throws InvitationNoLongerValidException {
        if (invitation.isAccepted() || invitation.isExpiredAt(Instant.now())) {
            throw new InvitationNoLongerValidException();
        }
    }

    private String hashToken(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}

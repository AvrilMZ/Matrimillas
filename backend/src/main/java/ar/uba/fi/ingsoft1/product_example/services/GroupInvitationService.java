package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupInvitation;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
@RequiredArgsConstructor
public class GroupInvitationService {

    private final GroupInvitationRepository invitationRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final InvitationMailService mailService;
    private final UserServiceImpl userService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.invitation.expiration:PT168H}")
    private Duration invitationExpiration;

    public InvitationDetailsDTO getInvitationDetails(String token) throws UserNotFoundException {
        GroupInvitation invitation = findValidInvitation(token);
        if (invitation.getGroup().isDissolved()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The group is dissolved");
        }
        return new InvitationDetailsDTO(
                invitation.getGroup().getName(),
                invitation.getInviterUser().getUser().username());
    }

    public void acceptInvitation(String token, Long authenticatedUserId) throws UserNotFoundException {
        GroupInvitation invitation = findValidInvitationForUpdate(token);
        if (invitation.getGroup().isDissolved()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The group is dissolved");
        }
        User authenticatedUser = userService.findById(authenticatedUserId);

        var canAccept = invitation.isOpenInvite() || invitation.getInvitedUser().equals(authenticatedUser);
        if (!canAccept) {
            // FIXME use a domain exception
            throw new AccessDeniedException("The invitation does not correspond to the authenticated user");
        }

        var existingMember = groupMemberRepository.findByGroupIdAndUserId(
                invitation.getGroup().getId(), authenticatedUserId);
        if (existingMember.isPresent()) {
            GroupMember member = existingMember.get();
            if (member.isActive()) {
                // FIXME use a domain exception
                throw new ResponseStatusException(HttpStatus.CONFLICT, "The user already belongs to the group");
            }
            member.reactivate(GroupRole.MEMBER);
            groupMemberRepository.save(member);
        } else {
            groupMemberRepository.save(new GroupMember(invitation.getGroup(), authenticatedUser, GroupRole.MEMBER));
        }
        invitation.accept(Instant.now());
    }

    void createInvite(GroupMember inviterUser, User invitedUser) {
        Instant now = Instant.now();
        if (invitationRepository.existsPendingInvitation(inviterUser.getGroup().getId(), invitedUser.getId(), now)) {
            // FIXME use a domain exception
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "There is already an active invitation for the user");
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

    private GroupInvitation findValidInvitation(String rawToken) {
        return invitationRepository
                .findByTokenHash(hashToken(rawToken))
                .map(invitation -> {
                    validatePending(invitation);
                    return invitation;
                })
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
    }

    private GroupInvitation findValidInvitationForUpdate(String rawToken) {
        GroupInvitation invitation = invitationRepository
                .findByTokenHashForUpdate(hashToken(rawToken))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
        validatePending(invitation);
        return invitation;
    }

    private void validatePending(GroupInvitation invitation) {
        if (invitation.isAccepted() || invitation.isExpiredAt(Instant.now())) {
            // FIXME use a domain exception
            throw new ResponseStatusException(
                    HttpStatus.GONE, "The invitation has expired or has already been accepted");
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

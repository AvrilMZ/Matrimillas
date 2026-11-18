package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.InvitationNoLongerValidException;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.InvitationDetailsDTO;

public interface GroupInvitationService {
    InvitationDetailsDTO getInvitationDetails(String token)
            throws UserNotFoundException, NoSuchEntityException, InvitationNoLongerValidException, ConflictException;

    void acceptInvitation(String token, Long authenticatedUserId)
            throws UserNotFoundException, NoSuchEntityException, InvitationNoLongerValidException,
                    MissingPermissionsException, ConflictException;

    void createInvite(GroupMember inviterUser, User invitedUser) throws ConflictException;
}

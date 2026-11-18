package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.model.transfer.PointTransfer;
import ar.uba.fi.ingsoft1.product_example.model.transfer.SelfTransferException;
import ar.uba.fi.ingsoft1.product_example.model.transfer.TransferMapper;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.DebtLimitExceededException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.transfer.TransferCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.transfer.TransferDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointTransferRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class TransferServiceImpl implements TransferService {

    private final GroupServiceImpl groupService;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final PointTransferRepository transferRepository;
    private final UserServiceImpl userService;
    private final PointMovementService pointMovementService;
    private final GroupMemberSettlementService settlementService;
    private final DebtAlertService debtAlertService;

    @Override
    public TransferDTO transfer(long groupId, String fromUsername, TransferCreateDTO data)
            throws GroupNotFoundException, MissingPermissionsException, MemberNotFoundException, UserNotFoundException,
                    SelfTransferException, DebtLimitExceededException {
        User sender =
                userService.findByUsername(fromUsername).orElseThrow(() -> new UserNotFoundException(fromUsername));
        Group group = groupService.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        GroupMember senderMember = groupService.requireMember(groupId, sender.getId());

        String toUsername = data.toUsername();
        if (fromUsername.equals(toUsername)) {
            throw new SelfTransferException();
        }

        User receiver = userService.findByUsername(toUsername).orElseThrow(() -> new UserNotFoundException(toUsername));
        GroupMember receiverMember = groupMemberRepository
                .findByGroupIdAndUserIdAndActiveTrue(groupId, receiver.getId())
                .orElseThrow(() -> new MemberNotFoundException(groupId, toUsername));

        pointMovementService.expirePoints(groupId, fromUsername);

        double balanceAfterTransfer = settlementService.calculateCurrentPoints(senderMember) - data.amount();
        if (balanceAfterTransfer < -group.getDebtLimit()) {
            throw new DebtLimitExceededException(-group.getDebtLimit() - balanceAfterTransfer);
        }

        sender.losePoints(data.amount());
        receiver.credit(data.amount());

        PointTransfer transfer =
                transferRepository.save(new PointTransfer(group, fromUsername, toUsername, data.amount()));
        pointMovementService.recordMovement(
                groupId,
                fromUsername,
                PointMovementType.TRANSFER,
                "Transfer sent to " + toUsername,
                "You sent " + data.amount() + " points to " + toUsername + ".",
                -data.amount());

        pointMovementService.recordMovement(
                groupId,
                toUsername,
                PointMovementType.TRANSFER,
                "Transfer received from " + fromUsername,
                "You received " + data.amount() + " points from " + fromUsername + ".",
                data.amount());

        debtAlertService.evaluate(senderMember);
        debtAlertService.evaluate(receiverMember);

        return TransferMapper.toTransferDTO(transfer);
    }

    @Override
    public List<TransferDTO> getTransfers(long groupId, String requesterUsername)
            throws GroupNotFoundException, MissingPermissionsException, UserNotFoundException {
        User requester = userService
                .findByUsername(requesterUsername)
                .orElseThrow(() -> new UserNotFoundException(requesterUsername));
        if (groupService.findById(groupId).isEmpty()) {
            throw new GroupNotFoundException(groupId);
        }
        groupService.requireMember(groupId, requester.getId());
        return transferRepository.findByGroupId(groupId).stream()
                .map(TransferMapper::toTransferDTO)
                .toList();
    }
}

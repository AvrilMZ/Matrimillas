package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;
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

    @Override
    public TransferDTO transfer(long groupId, String fromUsername, TransferCreateDTO data)
            throws GroupNotFoundException, MissingPermissionsException, MemberNotFoundException, UserNotFoundException,
                    SelfTransferException, DebtLimitExceededException {
        Group group = groupService.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        groupService.requireMember(groupId, fromUsername);

        String toUsername = data.toUsername();
        if (fromUsername.equals(toUsername)) {
            throw new SelfTransferException();
        }
        if (!groupMemberRepository.existsByGroupIdAndUsername(groupId, toUsername)) {
            throw new MemberNotFoundException(groupId, toUsername);
        }

        User sender = findUser(fromUsername);
        User receiver = findUser(toUsername);

        sender.debit(data.amount(), group.getDebtLimit());
        receiver.credit(data.amount());

        PointTransfer transfer =
                transferRepository.save(new PointTransfer(group, fromUsername, toUsername, data.amount()));
        return TransferMapper.toTransferDTO(transfer);
    }

    @Override
    public List<TransferDTO> getTransfers(long groupId, String requesterUsername)
            throws GroupNotFoundException, MissingPermissionsException {
        if (groupService.findById(groupId).isEmpty()) {
            throw new GroupNotFoundException(groupId);
        }
        groupService.requireMember(groupId, requesterUsername);
        return transferRepository.findByGroupId(groupId).stream()
                .map(TransferMapper::toTransferDTO)
                .toList();
    }

    private User findUser(String username) throws UserNotFoundException {
        return userRepository.findByUsername(username).orElseThrow(() -> new UserNotFoundException(username));
    }
}

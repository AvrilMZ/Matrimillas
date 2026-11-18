package ar.uba.fi.ingsoft1.product_example;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupExitReason;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMemberSettlement;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupStatus;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberSettlementRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GroupLeaveIntegrationTest {

    private static final AtomicLong USER_SEQUENCE = new AtomicLong(10_000);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private GroupMemberRepository groupMemberRepository;

    @Autowired
    private PointMovementRepository pointMovementRepository;

    @Autowired
    private GroupMemberSettlementRepository settlementRepository;

    @Test
    void memberLeavesAndDisappearsFromMembersAndLeaderboard() throws Exception {
        UserWithToken admin = createUser();
        UserWithToken member = createUser();
        long groupId = createGroup(admin.accessToken());

        Group group = groupRepository.findById(groupId).orElseThrow();
        member.user().credit(50);
        userRepository.save(member.user());
        GroupMember groupMember = groupMemberRepository.save(new GroupMember(group, member.user(), GroupRole.MEMBER));
        pointMovementRepository.save(new PointMovement(
                groupMember,
                PointMovementType.TASK,
                "Task approved",
                "Task approved",
                30,
                LocalDateTime.now(),
                Duration.ofDays(30)));

        mockMvc.perform(get("/groups/{groupId}/leave-preview", groupId)
                        .header("Authorization", bearer(member.accessToken())))
                .andExpectAll(status().isOk(), jsonPath("$.groupBalance").value(30.0));

        mockMvc.perform(delete("/groups/{groupId}/members/me", groupId)
                        .header("Authorization", bearer(member.accessToken())))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/groups/{groupId}/members", groupId).header("Authorization", bearer(admin.accessToken())))
                .andExpectAll(
                        status().isOk(), jsonPath("$[?(@.username == '%s')]".formatted(member.username()), hasSize(0)));
        mockMvc.perform(get("/groups/{groupId}/leaderboard", groupId)
                        .header("Authorization", bearer(admin.accessToken())))
                .andExpectAll(
                        status().isOk(), jsonPath("$[?(@.username == '%s')]".formatted(member.username()), hasSize(0)));

        GroupMember formerMember = groupMemberRepository
                .findByGroupIdAndUserId(groupId, member.user().getId())
                .orElseThrow();
        assertFalse(formerMember.isActive());
        assertEquals(
                20.0,
                userRepository.findById(member.user().getId()).orElseThrow().getBalance());

        List<GroupMemberSettlement> settlements = settlementRepository.findAll();
        assertEquals(1, settlements.size());
        assertEquals(30.0, settlements.getFirst().getPointsDeducted());
        assertEquals(GroupExitReason.VOLUNTARY_LEAVE, settlements.getFirst().getReason());
    }

    @Test
    void rejoiningAndLeavingAgainDoesNotDeductPointsTwice() throws Exception {
        UserWithToken admin = createUser();
        UserWithToken member = createUser();
        long groupId = createGroup(admin.accessToken());

        Group group = groupRepository.findById(groupId).orElseThrow();
        member.user().credit(50);
        userRepository.save(member.user());
        GroupMember groupMember = groupMemberRepository.save(new GroupMember(group, member.user(), GroupRole.MEMBER));
        pointMovementRepository.save(new PointMovement(
                groupMember,
                PointMovementType.TASK,
                "Task approved",
                "Task approved",
                30,
                LocalDateTime.now(),
                Duration.ofDays(30)));

        mockMvc.perform(delete("/groups/{groupId}/members/me", groupId)
                        .header("Authorization", bearer(member.accessToken())))
                .andExpect(status().isNoContent());

        GroupMember formerMember = groupMemberRepository
                .findByGroupIdAndUserId(groupId, member.user().getId())
                .orElseThrow();
        formerMember.reactivate(GroupRole.MEMBER);
        groupMemberRepository.save(formerMember);

        mockMvc.perform(get("/groups/{groupId}/leave-preview", groupId)
                        .header("Authorization", bearer(member.accessToken())))
                .andExpectAll(status().isOk(), jsonPath("$.groupBalance").value(0.0));

        mockMvc.perform(delete("/groups/{groupId}/members/me", groupId)
                        .header("Authorization", bearer(member.accessToken())))
                .andExpect(status().isNoContent());

        assertEquals(
                20.0,
                userRepository.findById(member.user().getId()).orElseThrow().getBalance());
        assertEquals(
                30.0,
                settlementRepository.findAll().stream()
                        .mapToDouble(GroupMemberSettlement::getPointsDeducted)
                        .sum());
    }

    @Test
    void adminLeavesAfterTransferringOwnership() throws Exception {
        UserWithToken admin = createUser();
        UserWithToken successor = createUser();
        long groupId = createGroup(admin.accessToken());

        Group group = groupRepository.findById(groupId).orElseThrow();
        GroupMember successorMember =
                groupMemberRepository.save(new GroupMember(group, successor.user(), GroupRole.REVIEWER));

        mockMvc.perform(delete("/groups/{groupId}/members/me", groupId)
                        .queryParam("newOwnerUsername", successor.username())
                        .header("Authorization", bearer(admin.accessToken())))
                .andExpect(status().isNoContent());

        assertEquals(GroupRole.ADMIN, successorMember.getRole());
        assertTrue(successorMember.isActive());
        GroupMember formerAdmin = groupMemberRepository
                .findByGroupIdAndUserId(groupId, admin.user().getId())
                .orElseThrow();
        assertFalse(formerAdmin.isActive());
    }

    @Test
    void soleMemberLeavingDissolvesGroup() throws Exception {
        UserWithToken admin = createUser();
        long groupId = createGroup(admin.accessToken());

        mockMvc.perform(delete("/groups/{groupId}/members/me", groupId)
                        .header("Authorization", bearer(admin.accessToken())))
                .andExpect(status().isNoContent());

        Group group = groupRepository.findById(groupId).orElseThrow();
        assertEquals(GroupStatus.DISSOLVED, group.getStatus());
        assertTrue(group.isDissolved());

        GroupMember formerMember = groupMemberRepository
                .findByGroupIdAndUserId(groupId, admin.user().getId())
                .orElseThrow();
        assertFalse(formerMember.isActive());
    }

    private UserWithToken createUser() throws Exception {
        long sequence = USER_SEQUENCE.incrementAndGet();
        String username = "leaveuser" + sequence;
        MvcResult result = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "username": "%s",
                                  "displayName": "Leave User",
                                  "email": "%s@example.com",
                                  "password": "Password0*",
                                  "birthDate": "2000-05-17"
                                }
                                """
                                        .formatted(username, username)))
                .andExpect(status().isCreated())
                .andReturn();
        String accessToken = JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
        User user = userRepository.findByUsername(username).orElseThrow();
        return new UserWithToken(user, accessToken);
    }

    private long createGroup(String accessToken) throws Exception {
        MvcResult result = mockMvc.perform(post("/groups")
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Leave Group\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Number groupId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return groupId.longValue();
    }

    private String bearer(String accessToken) {
        return "Bearer " + accessToken;
    }

    private record UserWithToken(User user, String accessToken) {
        String username() {
            return user.getUsername();
        }
    }
}

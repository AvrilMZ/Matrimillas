package ar.uba.fi.ingsoft1.product_example;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
class GroupKickIntegrationTest {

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
    void adminKicksMemberAndMemberDisappearsFromMembersAndLeaderboard() throws Exception {
        UserWithToken admin = createUser();
        UserWithToken target = createUser();
        long groupId = createGroup(admin.accessToken());

        Group group = groupRepository.findById(groupId).orElseThrow();
        target.user().credit(50);
        userRepository.save(target.user());
        GroupMember groupMember = groupMemberRepository.save(new GroupMember(group, target.user(), GroupRole.MEMBER));
        pointMovementRepository.save(new PointMovement(
                groupMember,
                PointMovementType.TASK,
                "Task approved",
                "Task approved",
                30,
                LocalDateTime.now(),
                Duration.ofDays(30)));

        mockMvc.perform(delete("/groups/{groupId}/members/{username}", groupId, target.username())
                        .header("Authorization", bearer(admin.accessToken())))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/groups/{groupId}/members", groupId).header("Authorization", bearer(admin.accessToken())))
                .andExpectAll(
                        status().isOk(), jsonPath("$[?(@.username == '%s')]".formatted(target.username()), hasSize(0)));
        mockMvc.perform(get("/groups/{groupId}/leaderboard", groupId)
                        .header("Authorization", bearer(admin.accessToken())))
                .andExpectAll(
                        status().isOk(), jsonPath("$[?(@.username == '%s')]".formatted(target.username()), hasSize(0)));

        GroupMember formerMember = groupMemberRepository
                .findByGroupIdAndUserId(groupId, target.user().getId())
                .orElseThrow();
        assertFalse(formerMember.isActive());
        assertEquals(
                20.0,
                userRepository.findById(target.user().getId()).orElseThrow().getBalance());

        List<GroupMemberSettlement> settlements = settlementRepository.findAll();
        assertEquals(1, settlements.size());
        assertEquals(30.0, settlements.getFirst().getPointsDeducted());
        assertEquals(GroupExitReason.EXPULSION, settlements.getFirst().getReason());
    }

    @Test
    void adminKicksMemberWithNegativeDebtStillExpels() throws Exception {
        UserWithToken admin = createUser();
        UserWithToken target = createUser();
        long groupId = createGroup(admin.accessToken());

        Group group = groupRepository.findById(groupId).orElseThrow();
        group.changeDebtLimit(100);
        groupRepository.save(group);
        target.user().debit(10, 100);
        userRepository.save(target.user());

        GroupMember targetMember = groupMemberRepository.save(new GroupMember(group, target.user(), GroupRole.MEMBER));
        pointMovementRepository.save(new PointMovement(
                targetMember,
                PointMovementType.TASK,
                "Task approved",
                "Task approved",
                -10,
                LocalDateTime.now(),
                null));

        mockMvc.perform(delete("/groups/{groupId}/members/{username}", groupId, target.username())
                        .header("Authorization", bearer(admin.accessToken())))
                .andExpect(status().isNoContent());

        GroupMember formerMember = groupMemberRepository
                .findByGroupIdAndUserId(groupId, target.user().getId())
                .orElseThrow();
        assertFalse(formerMember.isActive());

        List<GroupMemberSettlement> settlements = settlementRepository.findAll();
        assertEquals(1, settlements.size());
        assertEquals(0.0, settlements.getFirst().getPointsDeducted());
        assertEquals(GroupExitReason.EXPULSION, settlements.getFirst().getReason());
    }

    @Test
    void expelledMemberCannotAccessMembersEndpoint() throws Exception {
        UserWithToken admin = createUser();
        UserWithToken target = createUser();
        long groupId = createGroup(admin.accessToken());

        Group group = groupRepository.findById(groupId).orElseThrow();
        groupMemberRepository.save(new GroupMember(group, target.user(), GroupRole.MEMBER));

        mockMvc.perform(delete("/groups/{groupId}/members/{username}", groupId, target.username())
                        .header("Authorization", bearer(admin.accessToken())))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/groups/{groupId}/members", groupId).header("Authorization", bearer(target.accessToken())))
                .andExpect(status().isForbidden());
    }

    @Test
    void memberRowPreservedAfterKick() throws Exception {
        // NOTE: Delivery (TaskSubmission) preservation is covered by the soft-delete strategy:
        // GroupMember.row is never deleted, only marked active=false. This test verifies the
        // row survives; delivery rows keep their FK to the (now inactive) GroupMember.
        UserWithToken admin = createUser();
        UserWithToken target = createUser();
        long groupId = createGroup(admin.accessToken());

        Group group = groupRepository.findById(groupId).orElseThrow();
        GroupMember targetMember = groupMemberRepository.save(new GroupMember(group, target.user(), GroupRole.MEMBER));

        mockMvc.perform(delete("/groups/{groupId}/members/{username}", groupId, target.username())
                        .header("Authorization", bearer(admin.accessToken())))
                .andExpect(status().isNoContent());

        GroupMember formerMember = groupMemberRepository
                .findByGroupIdAndUserId(groupId, target.user().getId())
                .orElseThrow();
        assertEquals(targetMember.getId(), formerMember.getId());
        assertFalse(formerMember.isActive());
    }

    @Test
    void actorCannotKickThemselves() throws Exception {
        UserWithToken admin = createUser();
        long groupId = createGroup(admin.accessToken());

        mockMvc.perform(delete("/groups/{groupId}/members/{username}", groupId, admin.username())
                        .header("Authorization", bearer(admin.accessToken())))
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$.detail")
                                .value(
                                        "You cannot kick yourself from the group. Use leave instead if you want to exit."));
    }

    @Test
    void nonAdminCannotKickAnotherMember() throws Exception {
        UserWithToken admin = createUser();
        UserWithToken member = createUser();
        UserWithToken target = createUser();
        long groupId = createGroup(admin.accessToken());

        Group group = groupRepository.findById(groupId).orElseThrow();
        groupMemberRepository.save(new GroupMember(group, member.user(), GroupRole.MEMBER));
        groupMemberRepository.save(new GroupMember(group, target.user(), GroupRole.MEMBER));

        mockMvc.perform(delete("/groups/{groupId}/members/{username}", groupId, target.username())
                        .header("Authorization", bearer(member.accessToken())))
                .andExpectAll(status().isForbidden());
    }

    @Test
    void kickUnknownMemberReturnsNotFound() throws Exception {
        UserWithToken admin = createUser();
        long groupId = createGroup(admin.accessToken());

        mockMvc.perform(delete("/groups/{groupId}/members/{username}", groupId, "nonexistent")
                        .header("Authorization", bearer(admin.accessToken())))
                .andExpectAll(status().isNotFound());
    }

    private UserWithToken createUser() throws Exception {
        long sequence = USER_SEQUENCE.incrementAndGet();
        String username = "kickuser" + sequence;
        MvcResult result = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "username": "%s",
                                  "displayName": "Kick User",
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
                        .content("{\"name\":\"Kick Group\"}"))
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

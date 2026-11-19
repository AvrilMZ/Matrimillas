package ar.uba.fi.ingsoft1.product_example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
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
class MemberBalanceIntegrationTest {

    private static final AtomicLong USER_SEQUENCE = new AtomicLong(20_000);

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
    void balancesAreLocalToMembershipsAndAggregateAcrossTheUsersGroups() throws Exception {
        UserWithToken adminA = createUser("balanceadmina");
        UserWithToken adminB = createUser("balanceadminb");
        UserWithToken member = createUser("balancemember");
        long groupA = createGroup(adminA.accessToken(), "Balance Group A");
        long groupB = createGroup(adminB.accessToken(), "Balance Group B");

        GroupMember memberInA = addMember(groupA, member.user());
        GroupMember memberInB = addMember(groupB, member.user());
        memberInA.credit(30);
        pointMovementRepository.save(new PointMovement(
                memberInA,
                PointMovementType.TASK,
                "Task approved",
                "Task approved",
                30,
                LocalDateTime.now(),
                Duration.ofDays(30)));
        groupMemberRepository.saveAll(List.of(memberInA, memberInB));

        long rewardId = createReward(groupA, adminA.accessToken());
        mockMvc.perform(post("/groups/{groupId}/rewards/{rewardId}/redeem", groupA, rewardId)
                        .header("Authorization", bearer(member.accessToken())))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/groups/{groupId}/balance", groupA).header("Authorization", bearer(member.accessToken())))
                .andExpectAll(status().isOk(), jsonPath("$.groupBalance").value(20.0));
        mockMvc.perform(get("/groups/{groupId}/balance", groupB).header("Authorization", bearer(member.accessToken())))
                .andExpectAll(status().isOk(), jsonPath("$.groupBalance").value(0.0));
        mockMvc.perform(get("/user").header("Authorization", bearer(member.accessToken())))
                .andExpectAll(status().isOk(), jsonPath("$.balance").value(20.0));

        assertEquals(20.0, groupMemberRepository.sumBalances());
        assertEquals(
                20.0, groupMemberRepository.sumBalancesByUserId(member.user().getId()));
        double movements = pointMovementRepository.sumAmountByMemberIdBefore(
                memberInA.getId(), LocalDateTime.now().plusDays(1));
        double settlements = settlementRepository.sumPointsDeductedByMemberId(memberInA.getId());
        assertEquals(movements - settlements, memberInA.getBalance());
    }

    private GroupMember addMember(long groupId, User user) {
        Group group = groupRepository.findById(groupId).orElseThrow();
        return groupMemberRepository.save(new GroupMember(group, user, GroupRole.MEMBER));
    }

    private long createReward(long groupId, String accessToken) throws Exception {
        MvcResult result = mockMvc.perform(post("/groups/{groupId}/rewards", groupId)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cinema\",\"cost\":10}"))
                .andExpect(status().isCreated())
                .andReturn();
        Number rewardId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return rewardId.longValue();
    }

    private UserWithToken createUser(String usernamePrefix) throws Exception {
        long sequence = USER_SEQUENCE.incrementAndGet();
        String username = usernamePrefix + sequence;
        MvcResult result = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "username": "%s",
                                  "displayName": "Balance User",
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

    private long createGroup(String accessToken, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/groups")
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Number groupId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return groupId.longValue();
    }

    private String bearer(String accessToken) {
        return "Bearer " + accessToken;
    }

    private record UserWithToken(User user, String accessToken) {}
}

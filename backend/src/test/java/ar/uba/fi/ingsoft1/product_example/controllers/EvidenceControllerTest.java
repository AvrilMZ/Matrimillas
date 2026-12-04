package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.services.FileService;
import ar.uba.fi.ingsoft1.product_example.services.GroupService;
import ar.uba.fi.ingsoft1.product_example.services.TaskService;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = EvidenceController.class)
@Import({SecurityConfig.class, JwtService.class})
class EvidenceControllerTest {

    private static final Long SUBMISSION_ID = 42L;
    private static final Long TASK_ID = 10L;
    private static final Long GROUP_ID = 1L;
    private static final String EVIDENCE_URL = "/submissions/42/evidence/evidence.png";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FileService fileService;

    @MockitoBean
    private GroupService groupService;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @TempDir
    Path tempDirectory;

    @BeforeEach
    void resolveUser() throws Exception {
        TestAuthentication.installJwtPrincipal();
        when(userRepository.existsById(anyLong())).thenReturn(true);
        when(userService.getUserIdByUsername(any())).thenReturn(1L);
    }

    private void givenUserCanAccessSubmission() throws Exception {
        when(taskService.getTaskIdForSubmission(SUBMISSION_ID)).thenReturn(TASK_ID);
        when(taskService.getGroupIdForTask(TASK_ID)).thenReturn(GROUP_ID);
        when(groupService.groupMemberHasRole(GROUP_ID, 1L, GroupRole.MEMBER)).thenReturn(true);
    }

    @Test
    @WithMockUser(username = "user_1")
    void downloadsEvidenceWhenAuthenticated() throws Exception {
        givenUserCanAccessSubmission();
        Path storedFile = tempDirectory.resolve("evidence.png");
        Files.write(storedFile, "content".getBytes());
        when(fileService.resolveFilepath("submissions/42/evidence", "evidence.png"))
                .thenReturn(Optional.of(storedFile));

        mockMvc.perform(get(EVIDENCE_URL))
                .andExpectAll(
                        status().isOk(),
                        content().contentType(MediaType.IMAGE_PNG),
                        content().bytes("content".getBytes()),
                        header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"evidence.png\""));
    }

    @Test
    void downloadingEvidenceWithoutAuthenticationIsRejected() throws Exception {
        mockMvc.perform(get(EVIDENCE_URL)).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "user_1")
    void evidenceReturnsForbiddenWhenUserIsNotAGroupMember() throws Exception {
        when(taskService.getTaskIdForSubmission(SUBMISSION_ID)).thenReturn(TASK_ID);
        when(taskService.getGroupIdForTask(TASK_ID)).thenReturn(GROUP_ID);
        when(groupService.groupMemberHasRole(GROUP_ID, 1L, GroupRole.MEMBER)).thenReturn(false);

        mockMvc.perform(get(EVIDENCE_URL)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user_1")
    void missingEvidenceReturnsNotFound() throws Exception {
        givenUserCanAccessSubmission();
        when(fileService.resolveFilepath("submissions/42/evidence", "missing.png"))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/submissions/42/evidence/missing.png")).andExpect(status().isNotFound());
    }
}

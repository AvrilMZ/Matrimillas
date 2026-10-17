package ar.uba.fi.ingsoft1.product_example.model.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.controllers.UserRestController;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.session.TokenDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.ForgotPasswordDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.ResetPasswordDTO;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class UserRestControllerTest {

    private UserRestController userRestController;
    private UserService userService;

    @BeforeEach
    void setup() {
        userService = mock(UserService.class);
        userRestController = new UserRestController(userService);
    }

    @Test
    void forgotPassword_callsServiceAndReturnsOk() throws UserNotFoundException {
        var dto = new ForgotPasswordDTO("user@example.com");

        ResponseEntity<Void> response = userRestController.forgotPassword(dto);

        verify(userService).requestPasswordReset("user@example.com");
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void resetPassword_callsServiceAndReturnsTokenDTO() throws Exception {
        var dto = new ResetPasswordDTO("sample-token", "NewPassword123$");
        var expectedTokens = new TokenDTO("access-token-123", "refresh-token-456");

        when(userService.resetPasswordAndLogin("sample-token", "NewPassword123$"))
                .thenReturn(expectedTokens);

        ResponseEntity<TokenDTO> response = userRestController.resetPassword(dto);

        verify(userService).resetPasswordAndLogin("sample-token", "NewPassword123$");
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("access-token-123", response.getBody().accessToken());
    }
}

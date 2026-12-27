package com.pms.exception.handler;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pms.controller.PmsController;
import com.pms.exception.BadRequestException;
import com.pms.exception.ConflictException;
import com.pms.exception.NotFoundException;
import com.pms.exception.ServiceUnavailableException;
import com.pms.exception.TooManyRequestsException;
import com.pms.exception.model.AttributeMessage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.resource.NoResourceFoundException;

class GlobalExceptionHandlerTest {

  private final StubController controller = new StubController();
  private MockMvc mvc;

  @BeforeEach
  void setUp() {
    mvc =
        MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  static Stream<Arguments> exceptions() {
    return Stream.of(
        Arguments.of(new NotFoundException("missing"), 404, "missing"),
        Arguments.of(new ConflictException("conflict"), 409, "conflict"),
        Arguments.of(new TooManyRequestsException("wait"), 429, "wait"),
        Arguments.of(new BadRequestException("bad"), 400, "bad"),
        Arguments.of(new IllegalArgumentException("illegal"), 400, "illegal"),
        Arguments.of(new ServiceUnavailableException("down"), 503, "down"),
        Arguments.of(new ServiceUnavailableException("down", new Exception()), 503, "down"),
        Arguments.of(new BadCredentialsException("who?"), 401, "who?"),
        Arguments.of(new AccessDeniedException("no"), 403, "no"),
        Arguments.of(
            new AuthorizationDeniedException("denied", new AuthorizationDecision(false)),
            403,
            "denied"),
        // internal details must not reach the caller
        Arguments.of(
            new IllegalStateException("jdbc:secret"), 500, "An unexpected error occurred"));
  }

  @ParameterizedTest
  @MethodSource("exceptions")
  void mapsExceptionToStatusAndBody(Exception exception, int status, String description)
      throws Exception {
    controller.toThrow = exception;

    mvc.perform(get("/throw"))
        .andExpect(status().is(status))
        .andExpect(jsonPath("$.code").value(status))
        .andExpect(jsonPath("$.description").value(description));
  }

  @Test
  void unknownPathIsNotFound() throws Exception {
    controller.toThrow = new NoResourceFoundException(HttpMethod.GET, "/nope", "nope");

    mvc.perform(get("/throw")).andExpect(status().isNotFound());
  }

  @Test
  void badRequestKeepsAttributeMessages() throws Exception {
    controller.toThrow =
        new BadRequestException(List.of(new AttributeMessage("email", "already used")));

    mvc.perform(get("/throw"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.attributes[0].attribute").value("email"))
        .andExpect(jsonPath("$.attributes[0].errors[0]").value("already used"));
  }

  @Test
  void listsEveryInvalidFieldOfAValidatedBody() throws Exception {
    postJson("/valid", "{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.attributes.length()").value(2));
  }

  /** Two invalid fields, one of them with two errors, used to break the handler itself. */
  @Test
  void listsEveryInvalidFieldWhenTheParameterIsConstrainedToo() throws Exception {
    postJson("/valid-not-null", "{\"name\":\" \"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.attributes.length()").value(2))
        .andExpect(
            jsonPath("$.attributes[?(@.attribute == 'name')].errors.length()").value(2));
  }

  @Test
  void namesAnInvalidSimpleParameter() throws Exception {
    mvc.perform(get("/param").param("page", "-1"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.attributes[0].attribute").value("page"));
  }

  @Test
  void missingParameterAndUnreadableBodyAreBadRequests() throws Exception {
    mvc.perform(get("/param")).andExpect(status().isBadRequest());
    mvc.perform(get("/param?page=abc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.description").value("Invalid value for 'page'"));
    postJson("/valid", "{broken").andExpect(status().isBadRequest());
  }

  @Test
  void createdResourceUriEndsWithItsId() throws Exception {
    postJson("/created", "{}")
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "http://localhost/created/5"));
  }

  private org.springframework.test.web.servlet.ResultActions postJson(String path, String body)
      throws Exception {
    return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
  }

  record Payload(@NotBlank @Size(min = 3) String name, @NotNull Integer age) {}

  @RestController
  static class StubController implements PmsController {
    private Exception toThrow;

    @GetMapping("/throw")
    void fail() throws Exception {
      throw toThrow;
    }

    @PostMapping("/valid")
    void valid(@RequestBody @Valid Payload payload) {}

    @PostMapping("/valid-not-null")
    void validNotNull(@RequestBody @Valid @NotNull Payload payload) {}

    @GetMapping("/param")
    void param(@RequestParam("page") @Min(0) int page) {}

    @PostMapping("/created")
    ResponseEntity<Void> created() {
      return ResponseEntity.created(getURI(5L)).build();
    }
  }
}

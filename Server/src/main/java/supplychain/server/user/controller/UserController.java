package supplychain.server.user.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import supplychain.server.audit.domain.Actor;
import supplychain.server.auth.domain.AuthenticatedUser;
import supplychain.server.auth.service.AccountService;
import supplychain.server.auth.service.ClientIp;
import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.UserStatus;
import supplychain.server.user.dto.CreateUserRequest;
import supplychain.server.user.dto.CreatedUserResponse;
import supplychain.server.user.dto.DeactivateUserRequest;
import supplychain.server.user.dto.UpdateUserRequest;
import supplychain.server.user.dto.UserResponse;
import supplychain.server.user.service.UserService;


@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final AccountService accountService;

    public UserController(UserService userService, AccountService accountService) {
        this.userService = userService;
        this.accountService = accountService;
    }

    /** GET /api/users?q=dupont&role=PHARMACIST&status=ACTIVE&siteId=3&page=0&size=20 */
    @GetMapping
    public PagedModel<UserResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) Long siteId,
            @PageableDefault(size = 20, sort = {"lastName", "firstName"}, direction = Sort.Direction.ASC)
            Pageable pageable) {
        return new PagedModel<>(userService.search(q, role, status, siteId, pageable));
    }

    /** GET /api/users/42 */
    @GetMapping("/{id}")
    public UserResponse get(@PathVariable Long id) {
        return userService.get(id);
    }

    /** POST /api/users: creates a PENDING account and sends the activation link. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedUserResponse create(@RequestBody @Valid CreateUserRequest body,
                                      @AuthenticationPrincipal AuthenticatedUser admin, HttpServletRequest request) {
        return accountService.createUser(body, actor(admin, request));
    }

    /** PUT /api/users/42: the body carries the version read by the client */
    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @RequestBody @Valid UpdateUserRequest body,
                               @AuthenticationPrincipal AuthenticatedUser admin, HttpServletRequest request) {
        return userService.update(id, body, actor(admin, request));
    }

    /** POST /api/users/42/deactivate with { "reason": "..." } */
    @PostMapping("/{id}/deactivate")
    public UserResponse deactivate(@PathVariable Long id, @RequestBody @Valid DeactivateUserRequest body,
                                   @AuthenticationPrincipal AuthenticatedUser admin, HttpServletRequest request) {
        return userService.deactivate(id, body.reason(), actor(admin, request));
    }

    /** POST /api/users/42/reactivate */
    @PostMapping("/{id}/reactivate")
    public UserResponse reactivate(@PathVariable Long id,
                                   @AuthenticationPrincipal AuthenticatedUser admin, HttpServletRequest request) {
        return userService.reactivate(id, actor(admin, request));
    }

    /** POST /api/users/42/activation-link: sends the link of a PENDING account again */
    @PostMapping("/{id}/activation-link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendActivationLink(@PathVariable Long id) {
        accountService.sendActivationLink(id);
    }

    /** POST /api/users/42/password-reset: invalidates the password and sends a link to choose another */
    @PostMapping("/{id}/password-reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser admin,
                              HttpServletRequest request) {
        accountService.requestPasswordReset(id, admin, ClientIp.of(request));
    }

    private Actor actor(AuthenticatedUser admin, HttpServletRequest request) {
        return new Actor(admin.id(), admin.role(), ClientIp.of(request));
    }
}

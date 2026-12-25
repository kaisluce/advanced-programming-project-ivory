package supplychain.server.user.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;
import supplychain.server.user.dto.CreateUserRequest;
import supplychain.server.user.dto.UpdateUserRequest;
import supplychain.server.user.dto.UserResponse;
import supplychain.server.user.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Page<UserResponse> search(String q, Role role, UserStatus status, Long siteId, Pageable pageable) {
        String pattern = "%" + (q == null ? "" : q.trim().toLowerCase()) + "%";
        return userRepository.search(pattern, role, status, siteId, pageable).map(UserResponse::from);
    }

    public UserResponse get(Long id) {
        return UserResponse.from(findUser(id));
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        User user = new User(
                request.email().trim(),
                request.firstName(),
                request.lastName(),
                request.phone(),
                request.role(),
                request.siteId(),
                request.regionId(),
                request.supplierId());
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request) {
        User user = findUser(id);
        user.setEmail(request.email().trim());
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setPhone(request.phone());
        user.setRole(request.role());
        user.setSiteId(request.siteId());
        user.setRegionId(request.regionId());
        user.setSupplierId(request.supplierId());
        // Flush now so that the response carries the new version and updatedAt.
        return UserResponse.from(userRepository.saveAndFlush(user));
    }

    @Transactional
    public UserResponse deactivate(Long id, String reason) {
        User user = findUser(id);
        user.deactivate(reason);
        return UserResponse.from(userRepository.saveAndFlush(user));
    }

    @Transactional
    public UserResponse reactivate(Long id) {
        User user = findUser(id);
        user.reactivate();
        return UserResponse.from(userRepository.saveAndFlush(user));
    }

    private User findUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}

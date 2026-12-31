package supplychain.server.user.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.persistence.Column;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/**
 * User account, mapped to the "users" table created by the Prisma migrations.
 *
 * The site / region / supplier attachments are plain ids for now; they will become
 * {@code @ManyToOne} relations once the Site, Region and Supplier entities exist.
 *
 * {@code @DynamicUpdate} writes only the changed columns: saving a profile must not put back an old
 * failure count or lock, which the sign-in writes without changing the version.
 */
@Entity
@DynamicUpdate
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;
    private String firstName;
    private String lastName;
    private String phone;

    /** Argon2id / bcrypt hash; null until activation or after an admin reset. */
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    private Role role;

    @Enumerated(EnumType.STRING)
    private UserStatus status;

    private Long siteId;
    private Long regionId;
    private Long supplierId;

    private int failedLoginCount;
    private Instant lastFailedLoginAt;
    private Instant lockedUntil;
    private Instant lastLoginAt;
    private Instant passwordChangedAt;

    private Instant deactivatedAt;
    private String deactivationReason;

    private Long createdByUserId;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    /** Optimistic locking */
    @Version
    private Long version;

    /** Required by JPA. */
    protected User() {
    }

    public User(String email, String firstName, String lastName, String phone, Role role,
                Long siteId, Long regionId, Long supplierId) {
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
        this.role = role;
        this.siteId = siteId;
        this.regionId = regionId;
        this.supplierId = supplierId;
        this.status = UserStatus.PENDING;
    }

    /** Sets the three columns that CHECK ck_users_deactivation requires together. */
    public void deactivate(String reason) {
        this.status = UserStatus.INACTIVE;
        this.deactivatedAt = Instant.now();
        this.deactivationReason = reason;
    }

    public void reactivate() {
        this.status = UserStatus.ACTIVE;
        this.deactivatedAt = null;
        this.deactivationReason = null;
    }

    /** The user chose a first password. */
    public void activate(String passwordHash) {
        this.status = UserStatus.ACTIVE;
        changePassword(passwordHash);
    }

    /** Also ends a lock: the user has just proved to own the mailbox. */
    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
        this.passwordChangedAt = Instant.now();
        this.failedLoginCount = 0;
        this.lockedUntil = null;
    }

    /** Without a password, nobody can sign in to the account. */
    public void clearPassword() {
        this.passwordHash = null;
    }

    /** Only an ACTIVE account that is not locked may sign in (RG-ACC-05). */
    public boolean maySignIn(Instant now) {
        return status == UserStatus.ACTIVE && !isLocked(now);
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public Long getSiteId() {
        return siteId;
    }

    public void setSiteId(Long siteId) {
        this.siteId = siteId;
    }

    public Long getRegionId() {
        return regionId;
    }

    public void setRegionId(Long regionId) {
        this.regionId = regionId;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(Long supplierId) {
        this.supplierId = supplierId;
    }

    public int getFailedLoginCount() {
        return failedLoginCount;
    }

    public Instant getLastFailedLoginAt() {
        return lastFailedLoginAt;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public Instant getPasswordChangedAt() {
        return passwordChangedAt;
    }

    public Instant getDeactivatedAt() {
        return deactivatedAt;
    }

    public String getDeactivationReason() {
        return deactivationReason;
    }

    public Long getCreatedByUserId() {
        return createdByUserId;
    }

    public void setCreatedByUserId(Long createdByUserId) {
        this.createdByUserId = createdByUserId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}

package supplychain.server.referencedata.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "official_code", nullable = false, length = 14, unique = true)
    private String officialCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private Boolean thermosensitive = false;

    @Column(name = "storage_temp_min_c", precision = 4, scale = 1)
    private BigDecimal storageTempMinC;

    @Column(name = "storage_temp_max_c", precision = 4, scale = 1)
    private BigDecimal storageTempMaxC;

    @Column(name = "min_shelf_life_days", nullable = false)
    private Integer minShelfLifeDays = 30;

    @Column(name = "pack_size", nullable = false)
    private Integer packSize = 1;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private Long version = 0L;

    public Product() {
    }

    public Product(String officialCode, String name) {
        this.officialCode = officialCode;
        this.name = name;
        this.thermosensitive = false;
        this.minShelfLifeDays = 30;
        this.packSize = 1;
        this.active = true;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOfficialCode() {
        return officialCode;
    }

    public void setOfficialCode(String officialCode) {
        this.officialCode = officialCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getThermosensitive() {
        return thermosensitive;
    }

    public void setThermosensitive(Boolean thermosensitive) {
        this.thermosensitive = thermosensitive;
    }

    public BigDecimal getStorageTempMinC() {
        return storageTempMinC;
    }

    public void setStorageTempMinC(BigDecimal storageTempMinC) {
        this.storageTempMinC = storageTempMinC;
    }

    public BigDecimal getStorageTempMaxC() {
        return storageTempMaxC;
    }

    public void setStorageTempMaxC(BigDecimal storageTempMaxC) {
        this.storageTempMaxC = storageTempMaxC;
    }

    public Integer getMinShelfLifeDays() {
        return minShelfLifeDays;
    }

    public void setMinShelfLifeDays(Integer minShelfLifeDays) {
        this.minShelfLifeDays = minShelfLifeDays;
    }

    public Integer getPackSize() {
        return packSize;
    }

    public void setPackSize(Integer packSize) {
        this.packSize = packSize;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}

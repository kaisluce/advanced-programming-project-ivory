package supplychain.server.common.settings;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/** One row of app_settings, read only for now: the administration screen will add the writes. */
@Entity
@Immutable
@Table(name = "app_settings")
public class AppSetting {

    @Id
    private String settingKey;

    private String settingValue;

    /** Required by JPA. */
    protected AppSetting() {
    }

    public String getSettingKey() {
        return settingKey;
    }

    public String getSettingValue() {
        return settingValue;
    }
}

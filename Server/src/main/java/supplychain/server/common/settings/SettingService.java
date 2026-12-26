package supplychain.server.common.settings;

import org.springframework.stereotype.Service;

/** Reads the configurable values of app_settings. */
@Service
public class SettingService {

    private final AppSettingRepository appSettingRepository;

    public SettingService(AppSettingRepository appSettingRepository) {
        this.appSettingRepository = appSettingRepository;
    }

    /** @param defaultValue used when the key is missing (the H2 database of the tests has no settings) */
    public int getInt(String key, int defaultValue) {
        return appSettingRepository.findById(key)
                .map(setting -> Integer.parseInt(setting.getSettingValue()))
                .orElse(defaultValue);
    }
}

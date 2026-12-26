package uz.pdp.soliqDost.service.auth.api;

public interface TwoFactorSettingsService {

    void enable(Long userId, String secret, String code);
    void disable(Long userId, String currentPassword);
    boolean isEnabled(Long userId);
}

package uz.pdp.soliqDost.service.auth.api;

public interface LoginAttemptService {
    void loginFailed(String username);
    void loginSucceeded(String username);
}

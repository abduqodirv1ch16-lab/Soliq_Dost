package uz.pdp.soliqDost.service.auth.api;

import uz.pdp.soliqDost.dto.auth.ResetPasswordForm;

public interface PasswordResetService {

    void requestReset(String email);

    void resetPassword(
            String token,
            ResetPasswordForm form,
            String ip
    );
}
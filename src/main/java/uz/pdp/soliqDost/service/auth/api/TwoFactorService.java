package uz.pdp.soliqDost.service.auth.api;

public interface TwoFactorService {

    String generateSecret();
    String qrCodeDataUri(String username, String secret);
    boolean verifyCode(String secret, String code);

}

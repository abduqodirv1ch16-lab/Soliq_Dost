package uz.pdp.soliqDost.dto.reminder;

/** Yuborish natijasi. error: faqat xato turi (masalan "IllegalStateException"), foydalanuvchi ma'lumoti yoki token emas. */
public record SendResult(boolean success, String error) {

    public static SendResult ok() {
        return new SendResult(true, null);
    }

    public static SendResult failed(String error) {
        return new SendResult(false, error);
    }
}

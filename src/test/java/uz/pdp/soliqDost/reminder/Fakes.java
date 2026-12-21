package uz.pdp.soliqDost.reminder;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import uz.pdp.soliqDost.common.AuthenticatedUser;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.function.Function;

/**
 * Testlar uchun yordamchi. Mockito pom.xml da yo'q, shuning uchun repository interfeyslarining soxta nusxasi
 * JDK Proxy bilan yasaladi: faqat testga kerak metodlar nomi bo'yicha beriladi, qolgani UnsupportedOperationException tashlaydi
 * (test kutilmagan metodni chaqirsa, darhol sezilsin).
 */
public final class Fakes {

    private Fakes() {
    }

    @SuppressWarnings("unchecked")
    public static <T> T proxy(Class<T> type, Map<String, Function<Object[], Object>> methods) {
        InvocationHandler handler = (p, method, args) -> {
            Function<Object[], Object> impl = methods.get(method.getName());
            if (impl == null) {
                throw new UnsupportedOperationException("Fake'da yo'q metod: " + method.getName());
            }
            return impl.apply(args == null ? new Object[0] : args);
        };
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler);
    }

    /** Entity maydonini (private, shu jumladan BaseEntity dagi) reflection bilan o'rnatadi. */
    public static void set(Object target, String field, Object value) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(field);
                f.setAccessible(true);
                f.set(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
                // yuqori klassda qidiramiz
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalArgumentException("Maydon topilmadi: " + field);
    }

    /** Joriy foydalanuvchini o'rnatadi (CurrentUser.requireId() shu id ni qaytaradi). Testdan keyin clearUser() chaqiring. */
    public static void loginAs(long userId) {
        AuthenticatedUser principal = () -> userId;
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, AuthorityUtils.createAuthorityList("ROLE_USER")));
    }

    public static void clearUser() {
        SecurityContextHolder.clearContext();
    }
}

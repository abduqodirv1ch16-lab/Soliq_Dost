package uz.pdp.soliqDost.dto.calendar;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Admin muddat kiritish formasi. Tekshiruv annotatsiyalari (@NotBlank, @Size...) @Valid orqali ishlaydi;
 * xato matnlari messages/calendar_uz.properties dagi "NotBlank.form.title" kabi kalitlardan olinadi
 * (kalit nomi: annotatsiya.modelAttribute.maydon).
 */
@Getter
@Setter
public class DeadlineForm {

    @NotBlank
    @Size(max = 200)
    private String title;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dueDate;

    @NotBlank
    @Size(max = 40)
    private String regime;
}

package uz.pdp.soliqDost.dto.business;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class BusinessCreateDto {
    @NotBlank(message = "Business name is required")
    @Size(max = 200, message = "Name is too long")
    private String name;

    @NotBlank
    @Size(max = 32)
    private String stir;

    @NotBlank
    @Size(max = 120)
    private String activityType;

    @NotBlank
    @Size(max = 100)
    private String region;

    @NotNull
    @PositiveOrZero
    private Integer employeeCount;

    @NotNull
    @PositiveOrZero
    @Digits(integer = 16, fraction = 2)
    private BigDecimal annualTurnover;


}
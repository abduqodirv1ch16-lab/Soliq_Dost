package uz.pdp.soliqDost.dto.auth;

import jakarta.validation.GroupSequence;

public interface ValidationOrder {
    interface Required {}
    interface Format {}

    @GroupSequence({Required.class, Format.class})
    interface Sequence {}
}

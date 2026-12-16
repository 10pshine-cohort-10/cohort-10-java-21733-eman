package com.example.cms.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = MaxUtf8BytesValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface MaxUtf8Bytes {
    String message() default "Value must not exceed {value} bytes in UTF-8";
    int value();
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
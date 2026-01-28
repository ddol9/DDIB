package com.a406.ddib.queue.global.resolver.annotation;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Parameter(
        in = ParameterIn.HEADER,
        name = "X-User-Role",
        required = true,
        schema = @Schema(type = "string", allowableValues = {"USER", "ADMIN"}),
        description = "User Role (Header)"
)
public @interface UserRole {
}

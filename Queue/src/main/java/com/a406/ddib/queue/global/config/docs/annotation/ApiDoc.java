package com.a406.ddib.queue.global.config.docs.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

public @interface ApiDoc {

    String summary();

    String description() default "";

    String requestExample() default "";

    String responseExample() default "";

    Class<?> responseSchema() default Void.class;

    /**
     * 성공 응답 코드 (기본 200).
     */
    String successStatus() default "200";
}

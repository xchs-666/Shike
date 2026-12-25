package com.shike.common.audit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 管理操作审计注解：标注在 Controller 方法上，由 {@link AuditLogAspect} 拦截并写入 operation_log。
 * module / action 缺省时分别取 Controller 简单类名与方法名。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditLog {

    String module() default "";

    String action() default "";
}

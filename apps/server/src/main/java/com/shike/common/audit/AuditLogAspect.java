package com.shike.common.audit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.shike.auth.security.AuthPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aopalliance.aop.Advice;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.aop.Pointcut;
import org.springframework.aop.support.AbstractPointcutAdvisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 管理操作审计切面：拦截标注 {@link AuditLog} 的方法并写入 operation_log。
 * 项目未引入 aspectjweaver，因此用 Spring AOP 的 Advisor + MethodInterceptor 实现，
 * 由 {@link AuditConfiguration} 注册为基础设施 Advisor，供自动代理由应用。
 * 日志插入失败只告警，不影响业务；异常会原样重抛。
 */
@Slf4j
public class AuditLogAspect extends AbstractPointcutAdvisor implements MethodInterceptor {

    private static final int PARAMS_MAX_LENGTH = 2000;
    private static final int ERROR_MAX_LENGTH = 480;
    private static final int UA_MAX_LENGTH = 512;
    private static final int IP_MAX_LENGTH = 64;
    private static final List<String> SENSITIVE_KEYWORDS =
            List.of("password", "apikey", "secret", "token", "authorization");

    private final OperationLogMapper operationLogMapper;
    private final ObjectMapper objectMapper;

    public AuditLogAspect(OperationLogMapper operationLogMapper, ObjectMapper objectMapper) {
        this.operationLogMapper = operationLogMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public Pointcut getPointcut() {
        return AnnotationMatchingPointcut.forMethodAnnotation(AuditLog.class);
    }

    @Override
    public Advice getAdvice() {
        return this;
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        OperationLog entry = new OperationLog();
        long start = System.currentTimeMillis();
        fillOperator(entry);
        fillRequest(entry);
        fillModuleAction(invocation.getMethod(), entry);
        entry.setParams(serializeParams(invocation.getArguments()));
        try {
            Object result = invocation.proceed();
            entry.setStatus("SUCCESS");
            return result;
        } catch (Throwable throwable) {
            entry.setStatus("FAILED");
            entry.setErrorMessage(truncate(throwable.getMessage(), ERROR_MAX_LENGTH));
            throw throwable;
        } finally {
            entry.setCostMs((int) (System.currentTimeMillis() - start));
            saveQuietly(entry);
        }
    }

    private void fillOperator(OperationLog entry) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthPrincipal principal) {
            entry.setOperatorId(principal.userId());
            entry.setOperatorName(principal.username());
        }
    }

    private void fillRequest(OperationLog entry) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            entry.setMethod(request.getMethod());
            entry.setPath(request.getRequestURI());
            entry.setIp(resolveClientIp(request));
            entry.setUserAgent(truncate(request.getHeader(HttpHeaders.USER_AGENT), UA_MAX_LENGTH));
        }
    }

    private void fillModuleAction(Method method, OperationLog entry) {
        AuditLog auditLog = method.getAnnotation(AuditLog.class);
        String module = auditLog == null ? "" : auditLog.module();
        String action = auditLog == null ? "" : auditLog.action();
        entry.setModule(StringUtils.hasText(module) ? module : method.getDeclaringClass().getSimpleName());
        entry.setAction(StringUtils.hasText(action) ? action : method.getName());
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwardedFor)) {
            int comma = forwardedFor.indexOf(',');
            String first = (comma >= 0 ? forwardedFor.substring(0, comma) : forwardedFor).trim();
            if (StringUtils.hasText(first)) {
                return truncate(first, IP_MAX_LENGTH);
            }
        }
        return truncate(request.getRemoteAddr(), IP_MAX_LENGTH);
    }

    private String serializeParams(Object[] args) {
        try {
            JsonNode tree = objectMapper.valueToTree(args);
            maskSensitive(tree);
            return truncate(objectMapper.writeValueAsString(tree), PARAMS_MAX_LENGTH);
        } catch (Exception exception) {
            log.warn("Failed to serialize audit params: {}", exception.getMessage());
            return "[]";
        }
    }

    private void maskSensitive(JsonNode node) {
        if (node instanceof ObjectNode objectNode) {
            List<Map.Entry<String, JsonNode>> fields = new ArrayList<>(objectNode.properties());
            for (Map.Entry<String, JsonNode> field : fields) {
                if (isSensitiveKey(field.getKey())) {
                    objectNode.put(field.getKey(), "***");
                } else {
                    maskSensitive(field.getValue());
                }
            }
        } else if (node instanceof ArrayNode arrayNode) {
            for (JsonNode child : arrayNode) {
                maskSensitive(child);
            }
        }
    }

    private boolean isSensitiveKey(String name) {
        String normalized = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return SENSITIVE_KEYWORDS.stream().anyMatch(normalized::contains);
    }

    private void saveQuietly(OperationLog entry) {
        try {
            operationLogMapper.insert(entry);
        } catch (Exception exception) {
            log.warn("Failed to persist operation log for {}/{}: {}",
                    entry.getModule(), entry.getAction(), exception.getMessage());
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}

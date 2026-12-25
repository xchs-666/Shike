package com.shike.common.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

/**
 * 注册审计切面。项目未引入 aspectjweaver，自动代理由
 * InfrastructureAdvisorAutoProxyCreator（@EnableTransactionManagement 注册）负责，
 * 它只应用 ROLE_INFRASTRUCTURE 的 Advisor，因此这里显式声明基础设施角色。
 */
@Configuration
public class AuditConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public AuditLogAspect auditLogAspect(OperationLogMapper operationLogMapper, ObjectMapper objectMapper) {
        return new AuditLogAspect(operationLogMapper, objectMapper);
    }
}

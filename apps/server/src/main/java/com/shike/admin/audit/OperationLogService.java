package com.shike.admin.audit;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shike.admin.dto.OperationLogItem;
import com.shike.admin.dto.OperationLogPageData;
import com.shike.common.api.ErrorCode;
import com.shike.common.audit.OperationLog;
import com.shike.common.audit.OperationLogMapper;
import com.shike.common.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OperationLogService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");

    private final OperationLogMapper operationLogMapper;

    public OperationLogPageData list(int page, int size, String module, String action, String operator,
                                     String status, LocalDate from, LocalDate to) {
        if (status != null && !"SUCCESS".equals(status) && !"FAILED".equals(status)) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "status 只能为 SUCCESS 或 FAILED");
        }
        Page<OperationLog> pageRequest = new Page<>(page, size);
        LambdaQueryWrapper<OperationLog> wrapper = Wrappers.lambdaQuery(OperationLog.class)
                .like(StringUtils.hasText(module), OperationLog::getModule, module)
                .like(StringUtils.hasText(action), OperationLog::getAction, action)
                .like(StringUtils.hasText(operator), OperationLog::getOperatorName, operator)
                .eq(StringUtils.hasText(status), OperationLog::getStatus, status)
                .ge(from != null, OperationLog::getCreatedAt, toUtcStart(from))
                .lt(to != null, OperationLog::getCreatedAt, toUtcStart(to == null ? null : to.plusDays(1)))
                .orderByDesc(OperationLog::getId);
        Page<OperationLog> result = operationLogMapper.selectPage(pageRequest, wrapper);
        List<OperationLogItem> items = result.getRecords().stream()
                .map(this::toItem)
                .toList();
        return new OperationLogPageData(items, result.getTotal(), page, size);
    }

    private OperationLogItem toItem(OperationLog log) {
        return new OperationLogItem(
                log.getId(),
                log.getOperatorId(),
                log.getOperatorName(),
                log.getModule(),
                log.getAction(),
                log.getMethod(),
                log.getPath(),
                log.getIp(),
                log.getParams(),
                log.getStatus(),
                log.getErrorMessage(),
                log.getCostMs(),
                log.getCreatedAt() == null
                        ? null
                        : ZonedDateTime.of(log.getCreatedAt(), ZoneOffset.UTC)
                                .withZoneSameInstant(APP_ZONE)
                                .toOffsetDateTime()
        );
    }

    private static LocalDateTime toUtcStart(LocalDate date) {
        if (date == null) {
            return null;
        }
        return LocalDateTime.ofInstant(date.atStartOfDay(APP_ZONE).toInstant(), ZoneOffset.UTC);
    }
}

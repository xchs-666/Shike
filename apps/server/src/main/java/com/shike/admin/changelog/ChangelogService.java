package com.shike.admin.changelog;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shike.admin.dto.ChangelogItem;
import com.shike.admin.dto.ChangelogListData;
import com.shike.admin.dto.ChangelogSaveRequest;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChangelogService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");
    private static final int PUBLISHED = 1;

    private final ChangelogMapper changelogMapper;

    public ChangelogListData adminList(int page, int size, Boolean published) {
        LambdaQueryWrapper<Changelog> wrapper = baseOrder(
                Wrappers.lambdaQuery(Changelog.class));
        if (published != null) {
            wrapper.eq(Changelog::getPublished, published ? 1 : 0);
        }
        Page<Changelog> result = changelogMapper.selectPage(new Page<>(page, size), wrapper);
        return new ChangelogListData(
                result.getRecords().stream().map(this::toItem).toList(),
                result.getTotal(),
                page,
                size
        );
    }

    public ChangelogItem create(ChangelogSaveRequest request, Long adminId) {
        validatePublished(request.published());
        String version = request.version().trim();
        ensureVersionAvailable(version, null);

        Changelog entry = new Changelog();
        entry.setVersion(version);
        entry.setTitle(request.title().trim());
        entry.setContent(request.content().trim());
        entry.setTags(trimToNull(request.tags()));
        entry.setPublished(request.published());
        entry.setCreatedBy(adminId);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        entry.setCreatedAt(now);
        entry.setUpdatedAt(now);
        try {
            changelogMapper.insert(entry);
        } catch (DuplicateKeyException exception) {
            throw new ApiException(ErrorCode.CONFLICT, "版本号已存在");
        }
        return toItem(entry);
    }

    public ChangelogItem update(Long id, ChangelogSaveRequest request) {
        validatePublished(request.published());
        Changelog entry = requireEntry(id);
        String version = request.version().trim();
        ensureVersionAvailable(version, id);

        entry.setVersion(version);
        entry.setTitle(request.title().trim());
        entry.setContent(request.content().trim());
        entry.setTags(trimToNull(request.tags()));
        entry.setPublished(request.published());
        entry.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        try {
            changelogMapper.updateById(entry);
        } catch (DuplicateKeyException exception) {
            throw new ApiException(ErrorCode.CONFLICT, "版本号已存在");
        }
        return toItem(entry);
    }

    public ChangelogItem publish(Long id, Integer published) {
        validatePublished(published);
        Changelog entry = requireEntry(id);
        entry.setPublished(published);
        entry.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        changelogMapper.updateById(entry);
        return toItem(entry);
    }

    public void delete(Long id) {
        Changelog entry = requireEntry(id);
        changelogMapper.deleteById(entry.getId());
    }

    /**
     * 公开端只返回已发布内容，草稿永不对外暴露；
     * published 查询参数仅用于契约兼容。
     */
    public ChangelogListData publicList(int page, int size, Boolean published) {
        LambdaQueryWrapper<Changelog> wrapper = baseOrder(
                Wrappers.lambdaQuery(Changelog.class))
                .eq(Changelog::getPublished, PUBLISHED);
        Page<Changelog> result = changelogMapper.selectPage(new Page<>(page, size), wrapper);
        return new ChangelogListData(
                result.getRecords().stream().map(this::toItem).toList(),
                result.getTotal(),
                page,
                size
        );
    }

    private LambdaQueryWrapper<Changelog> baseOrder(LambdaQueryWrapper<Changelog> wrapper) {
        return wrapper.orderByDesc(Changelog::getCreatedAt)
                .orderByDesc(Changelog::getId);
    }

    private Changelog requireEntry(Long id) {
        Changelog entry = changelogMapper.selectById(id);
        if (entry == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "更新日志不存在");
        }
        return entry;
    }

    private void validatePublished(Integer published) {
        if (published == null || (published != 0 && published != 1)) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "发布状态不合法");
        }
    }

    private void ensureVersionAvailable(String version, Long excludeId) {
        Long count = changelogMapper.selectCount(Wrappers.lambdaQuery(Changelog.class)
                .eq(Changelog::getVersion, version)
                .ne(excludeId != null, Changelog::getId, excludeId));
        if (count != null && count > 0) {
            throw new ApiException(ErrorCode.CONFLICT, "版本号已存在");
        }
    }

    private ChangelogItem toItem(Changelog entry) {
        return new ChangelogItem(
                entry.getId(),
                entry.getVersion(),
                entry.getTitle(),
                entry.getContent(),
                entry.getTags(),
                entry.getPublished(),
                toOffsetDateTime(entry.getCreatedAt())
        );
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private OffsetDateTime toOffsetDateTime(LocalDateTime value) {
        if (value == null) {
            return null;
        }
        return ZonedDateTime.of(value, ZoneOffset.UTC)
                .withZoneSameInstant(APP_ZONE)
                .toOffsetDateTime();
    }
}

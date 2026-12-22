package com.shike.record;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shike.record.dto.RecordListData;
import com.shike.record.dto.RecordResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RecordService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");

    private final DietRecordMapper dietRecordMapper;

    public RecordListData list(Long userId, LocalDate date, int page, int size) {
        LocalDate targetDate = date != null ? date : LocalDate.now(APP_ZONE);
        Page<DietRecord> pageRequest = new Page<>(page, size);
        LambdaQueryWrapper<DietRecord> wrapper = Wrappers.lambdaQuery(DietRecord.class)
                .eq(DietRecord::getUserId, userId)
                .eq(DietRecord::getRecordedDate, targetDate)
                .orderByDesc(DietRecord::getRecordedAt)
                .orderByDesc(DietRecord::getId);
        Page<DietRecord> result = dietRecordMapper.selectPage(pageRequest, wrapper);
        List<RecordResponse> items = result.getRecords().stream()
                .map(this::toResponse)
                .toList();
        return new RecordListData(items, result.getTotal(), page, size);
    }

    private RecordResponse toResponse(DietRecord record) {
        return new RecordResponse(
                record.getId(),
                record.getFoodId(),
                record.getRecognitionId(),
                record.getFoodName(),
                record.getGrams(),
                record.getMealType(),
                toOffsetDateTime(record.getRecordedAt()),
                record.getRecordedDate(),
                record.getCaloriePer100g(),
                record.getProteinPer100g(),
                record.getCarbsPer100g(),
                record.getFatPer100g(),
                record.getCalories(),
                record.getProteinG(),
                record.getCarbsG(),
                record.getFatG(),
                toOffsetDateTime(record.getCreatedAt())
        );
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

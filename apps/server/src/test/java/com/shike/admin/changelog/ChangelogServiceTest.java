package com.shike.admin.changelog;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shike.admin.dto.ChangelogItem;
import com.shike.admin.dto.ChangelogListData;
import com.shike.admin.dto.ChangelogSaveRequest;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChangelogServiceTest {

    private static final Long ADMIN_ID = 2L;

    @Mock
    private ChangelogMapper mapper;

    private ChangelogService service;

    @BeforeAll
    static void initLambdaCache() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                Changelog.class
        );
    }

    @BeforeEach
    void setUp() {
        service = new ChangelogService(mapper);
    }

    @Test
    void createRejectsDuplicateVersion() {
        when(mapper.selectCount(any())).thenReturn(1L);

        ChangelogSaveRequest request = new ChangelogSaveRequest("v0.2.0", "标题", "内容", null, 1);
        ApiException exception = assertThrows(ApiException.class,
                () -> service.create(request, ADMIN_ID));

        assertEquals(ErrorCode.CONFLICT, exception.getErrorCode());
        verify(mapper, never()).insert(any(Changelog.class));
    }

    @Test
    void createNormalizesFieldsAndRecordsAdmin() {
        when(mapper.selectCount(any())).thenReturn(0L);
        when(mapper.insert(any(Changelog.class))).thenAnswer(invocation -> {
            Changelog entry = invocation.getArgument(0);
            entry.setId(11L);
            return 1;
        });

        ChangelogItem item = service.create(
                new ChangelogSaveRequest(" v0.2.0 ", " 新增 AI 营养师 ", " 正文 ", " AI,对话 ", 0),
                ADMIN_ID);

        assertEquals("v0.2.0", item.version());
        assertEquals("新增 AI 营养师", item.title());
        assertEquals(0, item.published());
        assertNotNull(item.createdAt());

        ArgumentCaptor<Changelog> captor = ArgumentCaptor.forClass(Changelog.class);
        verify(mapper).insert(captor.capture());
        Changelog saved = captor.getValue();
        assertEquals("v0.2.0", saved.getVersion());
        assertEquals(ADMIN_ID, saved.getCreatedBy());
        assertEquals(0, saved.getPublished());
    }

    @Test
    void publicListAlwaysFiltersPublishedOnly() {
        Changelog draft = new Changelog();
        draft.setId(1L);
        draft.setVersion("v0.1.0");
        draft.setTitle("草稿");
        draft.setContent("草稿内容");
        draft.setPublished(0);
        draft.setCreatedAt(LocalDateTime.of(2026, 12, 25, 4, 0));

        Changelog published = new Changelog();
        published.setId(2L);
        published.setVersion("v0.2.0");
        published.setTitle("已发布");
        published.setContent("已发布内容");
        published.setPublished(1);
        published.setCreatedAt(LocalDateTime.of(2026, 12, 25, 4, 0));

        Page<Changelog> page = new Page<>(1, 20);
        page.setRecords(List.of(published));
        page.setTotal(1);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);

        ChangelogListData data = service.publicList(1, 20, true);

        assertEquals(1, data.total());
        assertEquals(1, data.items().size());
        assertEquals("v0.2.0", data.items().get(0).version());
        assertEquals("2026-12-25T12:00+08:00", data.items().get(0).createdAt().toString());

        ArgumentCaptor<Wrapper<Changelog>> wrapperCaptor = ArgumentCaptor.forClass(Wrapper.class);
        verify(mapper).selectPage(any(Page.class), wrapperCaptor.capture());
        assertTrue(wrapperCaptor.getValue().getSqlSegment().contains("published"));
    }

    @Test
    void adminListWithoutPublishedParamAddsNoFilter() {
        when(mapper.selectPage(any(Page.class), any())).thenReturn(new Page<>(1, 20));

        service.adminList(1, 20, null);

        ArgumentCaptor<Wrapper<Changelog>> wrapperCaptor = ArgumentCaptor.forClass(Wrapper.class);
        verify(mapper).selectPage(any(Page.class), wrapperCaptor.capture());
        assertFalse(wrapperCaptor.getValue().getSqlSegment().contains("published"));
    }
}

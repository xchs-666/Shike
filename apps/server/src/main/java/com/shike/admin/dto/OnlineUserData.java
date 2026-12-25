package com.shike.admin.dto;

import java.util.List;

public record OnlineUserData(List<OnlineUserItem> items, long total) {
}

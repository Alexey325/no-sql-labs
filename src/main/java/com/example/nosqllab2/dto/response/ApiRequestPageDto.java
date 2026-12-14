package com.example.nosqllab2.dto.response;

import java.util.List;

public record ApiRequestPageDto<T>(List<T> items, String nextCursor) {
}

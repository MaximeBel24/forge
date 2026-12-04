package com.maxime.forge.workout;

import org.springframework.data.domain.Slice;

import java.util.List;

public record SessionListResponse(List<SessionSummary> sessions, int page, boolean hasNext) {

    public static SessionListResponse from(Slice<SessionSummary> slice) {
        return new SessionListResponse(
                slice.getContent(),
                slice.getNumber(),
                slice.hasNext()
        );
    }
}

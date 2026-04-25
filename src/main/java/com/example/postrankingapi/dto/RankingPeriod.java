package com.example.postrankingapi.dto;

import java.time.LocalDateTime;

public enum RankingPeriod {

    ALL,
    DAILY,
    WEEKLY;

    public LocalDateTime getStartAt(LocalDateTime now) {
        return switch (this) {
            case ALL -> LocalDateTime.MIN;
            case DAILY -> now.minusDays(1);
            case WEEKLY -> now.minusDays(7);
        };
    }
}

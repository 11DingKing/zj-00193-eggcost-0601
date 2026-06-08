package com.eggcost.enums;

import lombok.Getter;

@Getter
public enum FarmScaleTier {

    SMALL("小型场", 0, 30000),
    MEDIUM("中型场", 30000, 50000),
    LARGE("大型场", 50000, Integer.MAX_VALUE);

    private final String description;
    private final int minChickens;
    private final int maxChickens;

    FarmScaleTier(String description, int minChickens, int maxChickens) {
        this.description = description;
        this.minChickens = minChickens;
        this.maxChickens = maxChickens;
    }

    public static FarmScaleTier fromChickenCount(Integer chickenCount) {
        if (chickenCount == null) {
            return SMALL;
        }
        for (FarmScaleTier tier : values()) {
            if (chickenCount >= tier.minChickens && chickenCount < tier.maxChickens) {
                return tier;
            }
        }
        return LARGE;
    }

    public boolean matches(Integer chickenCount) {
        if (chickenCount == null) return false;
        return chickenCount >= minChickens && chickenCount < maxChickens;
    }
}

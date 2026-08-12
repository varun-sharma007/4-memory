package com.example.fourmemory.contract;

public record DocumentFactDto(
        String type,
        boolean present,
        boolean verified
) {
}
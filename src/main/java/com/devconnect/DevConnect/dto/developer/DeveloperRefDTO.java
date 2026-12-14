package com.devconnect.DevConnect.dto.developer;

/** Minimal reference to a developer, used inside project responses (no nested entity graph). */
public record DeveloperRefDTO(Long developerId, String name) {}

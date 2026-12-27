package com.puphub.backend.service;

/** Published inside the creation transaction so that each feature can insert its defaults. */
public record PuppyCreatedEvent(Long puppyId) {
}

package com.puphub.backend.puppy;

/** Published inside the creation transaction so that each feature can insert its defaults. */
public record PuppyCreatedEvent(Long puppyId) {
}

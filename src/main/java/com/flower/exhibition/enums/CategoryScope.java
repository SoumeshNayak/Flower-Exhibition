package com.flower.exhibition.enums;

// Who may enter a category: both types, or only individuals, or only organizations
public enum CategoryScope {
    BOTH, INDIVIDUAL, ORGANIZATION;

    public boolean allows(ParticipantType type) {
        return this == BOTH || this.name().equals(type.name());
    }
}

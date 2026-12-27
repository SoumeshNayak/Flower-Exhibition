package com.flower.exhibition.server;

import com.flower.exhibition.entity.Category;
import com.flower.exhibition.enums.CategoryScope;
import com.flower.exhibition.enums.ParticipantType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoryScopeTest {

    private Category category(CategoryScope scope) {
        Category c = new Category();
        c.setAppliesTo(scope);
        return c;
    }

    @Test
    void bothIsOpenToEveryone() {
        Category c = category(CategoryScope.BOTH);
        assertTrue(c.allows(ParticipantType.INDIVIDUAL));
        assertTrue(c.allows(ParticipantType.ORGANIZATION));
    }

    @Test
    void individualOnlyIsClosedToOrganizations() {
        Category c = category(CategoryScope.INDIVIDUAL);
        assertTrue(c.allows(ParticipantType.INDIVIDUAL));
        assertFalse(c.allows(ParticipantType.ORGANIZATION));
    }

    @Test
    void organizationOnlyIsClosedToIndividuals() {
        Category c = category(CategoryScope.ORGANIZATION);
        assertFalse(c.allows(ParticipantType.INDIVIDUAL));
        assertTrue(c.allows(ParticipantType.ORGANIZATION));
    }
}

package com.flower.exhibition.server;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminEntryResultsServiceTest {

    private final List<Double> group = List.of(9.0, 8.5, 8.5, 7.0);

    @Test
    void highestAverageIsFirst() {
        assertEquals(1, AdminEntryResultsService.rankOf(group, 9.0));
    }

    @Test
    void tiedAveragesShareARankAndTheNextRankFollowsDirectly() {
        assertEquals(2, AdminEntryResultsService.rankOf(group, 8.5));
        assertEquals(3, AdminEntryResultsService.rankOf(group, 7.0));
    }

    @Test
    void jointWinnersBothGetFirst() {
        List<Double> tie = List.of(9.0, 9.0, 8.0);
        assertEquals(1, AdminEntryResultsService.rankOf(tie, 9.0));
        assertEquals(2, AdminEntryResultsService.rankOf(tie, 8.0));
    }
}

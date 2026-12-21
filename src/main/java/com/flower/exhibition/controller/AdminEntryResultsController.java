package com.flower.exhibition.controller;

import com.flower.exhibition.server.AdminEntryResultsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/results/entries")
@RequiredArgsConstructor
public class AdminEntryResultsController {

    private final AdminEntryResultsService service;

    @GetMapping
    public List<AdminEntryResultsService.EntryResult> entryResults() {
        return service.getEntryResults();
    }
}

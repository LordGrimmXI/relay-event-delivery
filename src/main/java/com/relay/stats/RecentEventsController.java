package com.relay.stats;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/events")
public class RecentEventsController {

    private final RecentEventsService recentEventsService;

    public RecentEventsController(RecentEventsService recentEventsService) {
        this.recentEventsService = recentEventsService;
    }

    @GetMapping
    public ResponseEntity<List<RecentEventSummary>> list(
            @RequestParam(required = false) String limit) {
        return ResponseEntity.ok(recentEventsService.list(limit));
    }
}
package com.puphub.backend.controller;

import com.puphub.backend.dto.DashboardResponse;
import com.puphub.backend.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    DashboardResponse get(@PathVariable Long puppyId) {
        return dashboardService.get(puppyId);
    }
}

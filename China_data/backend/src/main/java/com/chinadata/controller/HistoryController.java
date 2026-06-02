package com.chinadata.controller;

import com.chinadata.common.R;
import com.chinadata.entity.HistoryEvent;
import com.chinadata.service.HistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HistoryController {

    private final HistoryService historyService;

    @GetMapping("/history/events")
    public List<HistoryEvent> events(@RequestParam(required = false) String region) {
        return historyService.listByRegion(region);
    }

    @PostMapping("/admin/history/event")
    public R<?> save(@RequestBody HistoryEvent e) {
        return R.ok(historyService.save(e));
    }

    @DeleteMapping("/admin/history/event/{id}")
    public R<?> delete(@PathVariable Long id) {
        historyService.delete(id);
        return R.ok(Map.of("ok", true));
    }
}

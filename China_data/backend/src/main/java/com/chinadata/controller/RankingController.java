package com.chinadata.controller;

import com.chinadata.common.R;
import com.chinadata.dto.RankingCategoryDTO;
import com.chinadata.dto.RankingItemDTO;
import com.chinadata.entity.RankingCategory;
import com.chinadata.entity.RankingItem;
import com.chinadata.service.RankingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RankingController {

    private final RankingService rankingService;

    @GetMapping("/ranking/categories")
    public List<RankingCategory> categories() {
        return rankingService.listCategories();
    }

    @GetMapping("/ranking/items")
    public List<RankingItem> items(@RequestParam String categoryCode,
                                   @RequestParam(required = false) String region) {
        return rankingService.listItems(categoryCode, region);
    }

    // ===== 后台 =====

    @PostMapping("/admin/ranking/category")
    public R<?> saveCategory(@Valid @RequestBody RankingCategoryDTO dto) {
        return R.ok(rankingService.saveCategory(dto));
    }

    @DeleteMapping("/admin/ranking/category/{id}")
    public R<?> deleteCategory(@PathVariable Long id) {
        rankingService.deleteCategory(id);
        return R.ok(Map.of("ok", true));
    }

    @PostMapping("/admin/ranking/item")
    public R<?> saveItem(@Valid @RequestBody RankingItemDTO dto) {
        return R.ok(rankingService.saveItem(dto));
    }

    @DeleteMapping("/admin/ranking/item/{id}")
    public R<?> deleteItem(@PathVariable Long id) {
        rankingService.deleteItem(id);
        return R.ok(Map.of("ok", true));
    }
}

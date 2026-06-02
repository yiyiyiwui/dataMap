package com.chinadata.service;

import com.chinadata.dto.RankingCategoryDTO;
import com.chinadata.dto.RankingItemDTO;
import com.chinadata.entity.RankingCategory;
import com.chinadata.entity.RankingItem;

import java.util.List;

public interface RankingService {

    List<RankingCategory> listCategories();

    RankingCategory saveCategory(RankingCategoryDTO dto);

    void deleteCategory(Long id);

    /** 按维度 code 查找条目;regionAdcode 为空时返回该维度所有(全国榜) */
    List<RankingItem> listItems(String categoryCode, String regionAdcode);

    RankingItem saveItem(RankingItemDTO dto);

    void deleteItem(Long id);
}

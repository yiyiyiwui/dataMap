package com.chinadata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chinadata.common.BizException;
import com.chinadata.dto.RankingCategoryDTO;
import com.chinadata.dto.RankingItemDTO;
import com.chinadata.entity.RankingCategory;
import com.chinadata.entity.RankingItem;
import com.chinadata.mapper.RankingCategoryMapper;
import com.chinadata.mapper.RankingItemMapper;
import com.chinadata.service.RankingService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RankingServiceImpl implements RankingService {

    private final RankingCategoryMapper categoryMapper;
    private final RankingItemMapper itemMapper;

    @Override
    public List<RankingCategory> listCategories() {
        return categoryMapper.selectList(
                new LambdaQueryWrapper<RankingCategory>()
                        .orderByAsc(RankingCategory::getSortOrder)
                        .orderByAsc(RankingCategory::getId));
    }

    @Override
    @Transactional
    public RankingCategory saveCategory(RankingCategoryDTO dto) {
        RankingCategory c;
        if (dto.getId() == null) {
            // check duplicate code
            Long exist = categoryMapper.selectCount(
                    new LambdaQueryWrapper<RankingCategory>().eq(RankingCategory::getCode, dto.getCode()));
            if (exist > 0) throw new BizException("分类编码已存在");
            c = new RankingCategory();
            BeanUtils.copyProperties(dto, c);
            categoryMapper.insert(c);
        } else {
            c = categoryMapper.selectById(dto.getId());
            if (c == null) throw new BizException(404, "分类不存在");
            BeanUtils.copyProperties(dto, c);
            categoryMapper.updateById(c);
        }
        return c;
    }

    @Override
    @Transactional
    public void deleteCategory(Long id) {
        categoryMapper.deleteById(id);
        itemMapper.delete(new LambdaQueryWrapper<RankingItem>().eq(RankingItem::getCategoryId, id));
    }

    @Override
    public List<RankingItem> listItems(String categoryCode, String regionAdcode) {
        RankingCategory cat = categoryMapper.selectOne(
                new LambdaQueryWrapper<RankingCategory>().eq(RankingCategory::getCode, categoryCode));
        if (cat == null) return List.of();
        LambdaQueryWrapper<RankingItem> w = new LambdaQueryWrapper<RankingItem>()
                .eq(RankingItem::getCategoryId, cat.getId());
        if (regionAdcode != null && !regionAdcode.isBlank()) {
            w.eq(RankingItem::getRegionAdcode, regionAdcode);
        }
        return itemMapper.selectList(w
                .orderByAsc(RankingItem::getSortOrder)
                .orderByAsc(RankingItem::getRankNo)
                .orderByDesc(RankingItem::getScore));
    }

    @Override
    @Transactional
    public RankingItem saveItem(RankingItemDTO dto) {
        if (categoryMapper.selectById(dto.getCategoryId()) == null)
            throw new BizException("分类不存在");
        RankingItem it;
        if (dto.getId() == null) {
            it = new RankingItem();
            BeanUtils.copyProperties(dto, it);
            itemMapper.insert(it);
        } else {
            it = itemMapper.selectById(dto.getId());
            if (it == null) throw new BizException(404, "条目不存在");
            BeanUtils.copyProperties(dto, it);
            itemMapper.updateById(it);
        }
        return it;
    }

    @Override
    @Transactional
    public void deleteItem(Long id) {
        itemMapper.deleteById(id);
    }
}

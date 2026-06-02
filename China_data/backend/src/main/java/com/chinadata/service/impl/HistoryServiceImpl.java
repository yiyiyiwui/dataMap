package com.chinadata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chinadata.entity.HistoryEvent;
import com.chinadata.mapper.HistoryEventMapper;
import com.chinadata.service.HistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class HistoryServiceImpl implements HistoryService {

    private final HistoryEventMapper mapper;

    @Override
    public List<HistoryEvent> listByRegion(String regionAdcode) {
        LambdaQueryWrapper<HistoryEvent> w = new LambdaQueryWrapper<>();
        if (regionAdcode != null && !regionAdcode.isBlank()) {
            w.eq(HistoryEvent::getRegionAdcode, regionAdcode);
        }
        return mapper.selectList(w
                .orderByAsc(HistoryEvent::getSortOrder)
                .orderByAsc(HistoryEvent::getYear));
    }

    @Override
    @Transactional
    public HistoryEvent save(HistoryEvent e) {
        if (e.getId() == null) mapper.insert(e); else mapper.updateById(e);
        return e;
    }

    @Override
    @Transactional
    public void delete(Long id) { mapper.deleteById(id); }
}

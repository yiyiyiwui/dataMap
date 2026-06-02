package com.chinadata.service;

import com.chinadata.entity.HistoryEvent;

import java.util.List;

/** 历史沿革(预留) */
public interface HistoryService {

    List<HistoryEvent> listByRegion(String regionAdcode);

    HistoryEvent save(HistoryEvent e);

    void delete(Long id);
}

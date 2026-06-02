package com.chinadata.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chinadata.common.BizException;
import com.chinadata.common.Levels;
import com.chinadata.dto.NodeDTO;
import com.chinadata.dto.NodeSaveDTO;
import com.chinadata.entity.Node;
import com.chinadata.mapper.NodeMapper;
import com.chinadata.service.NodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class NodeServiceImpl implements NodeService {

    private final NodeMapper nodeMapper;

    @Override
    public Map<String, NodeDTO> getTree() {
        List<Node> all = nodeMapper.selectList(
                new LambdaQueryWrapper<Node>()
                        .orderByAsc(Node::getLevel)
                        .orderByAsc(Node::getSortOrder)
                        .orderByAsc(Node::getAdcode));
        Map<String, NodeDTO> dict = new LinkedHashMap<>();
        for (Node n : all) {
            NodeDTO dto = toDTO(n);
            dto.setChildren(new LinkedHashMap<>());
            dict.put(dto.getAdcode(), dto);
        }
        for (NodeDTO dto : dict.values()) {
            if (dto.getParentAdcode() != null && dict.containsKey(dto.getParentAdcode())) {
                dict.get(dto.getParentAdcode()).getChildren().put(dto.getAdcode(), dto);
            }
        }
        NodeDTO root = dict.get(Levels.ROOT_ADCODE);
        Map<String, NodeDTO> result = new LinkedHashMap<>();
        if (root != null) result.put(Levels.ROOT_ADCODE, root);
        return result;
    }

    @Override
    public NodeDTO getNode(String adcode) {
        Node n = nodeMapper.selectById(adcode);
        return n == null ? null : toDTO(n);
    }

    @Override
    @Transactional
    public NodeDTO create(NodeSaveDTO dto) {
        Node parent = nodeMapper.selectById(dto.getParentAdcode());
        if (parent == null) throw new BizException("父节点不存在");
        String adcode = dto.getAdcode() == null ? "" : dto.getAdcode().trim();
        if (adcode.isEmpty()) {
            adcode = "v_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        }
        if (nodeMapper.selectById(adcode) != null) {
            throw new BizException("该 adcode 已存在");
        }
        Integer level = dto.getLevel() != null ? dto.getLevel() : parent.getLevel() + 1;
        Node n = new Node();
        long now = System.currentTimeMillis();
        n.setAdcode(adcode);
        n.setParentAdcode(parent.getAdcode());
        n.setName(dto.getName().trim());
        n.setLevel(level);
        n.setLng(orEmpty(dto.getLng()));
        n.setLat(orEmpty(dto.getLat()));
        n.setInfoJson(JSON.toJSONString(dto.getInfo() == null ? Map.of() : dto.getInfo()));
        n.setCategoriesJson(JSON.toJSONString(dto.getCategories() == null ? Map.of() : dto.getCategories()));
        n.setPhotosJson(JSON.toJSONString(dto.getPhotos() == null ? List.of() : dto.getPhotos()));
        n.setSortOrder(0);
        n.setCreatedAt(now);
        n.setUpdatedAt(now);
        nodeMapper.insert(n);
        return toDTO(n);
    }

    @Override
    @Transactional
    public NodeDTO update(String adcode, NodeSaveDTO dto) {
        Node n = nodeMapper.selectById(adcode);
        if (n == null) throw new BizException(404, "节点不存在");

        // 改 adcode
        String newAdcode = dto.getAdcode() == null ? adcode : dto.getAdcode().trim();
        if (!newAdcode.equals(adcode)) {
            if (Levels.ROOT_ADCODE.equals(adcode)) throw new BizException("根节点不能改 adcode");
            if (nodeMapper.selectById(newAdcode) != null) throw new BizException("新的 adcode 已被占用");
            updateAdcode(adcode, newAdcode);
            n = nodeMapper.selectById(newAdcode);
        }

        if (dto.getName() != null) n.setName(dto.getName().trim());
        if (dto.getLng() != null) n.setLng(dto.getLng().trim());
        if (dto.getLat() != null) n.setLat(dto.getLat().trim());
        if (dto.getInfo() != null) n.setInfoJson(JSON.toJSONString(dto.getInfo()));
        if (dto.getCategories() != null) n.setCategoriesJson(JSON.toJSONString(dto.getCategories()));
        if (dto.getPhotos() != null) n.setPhotosJson(JSON.toJSONString(dto.getPhotos()));
        n.setUpdatedAt(System.currentTimeMillis());
        nodeMapper.updateById(n);
        return toDTO(n);
    }

    private void updateAdcode(String oldAdcode, String newAdcode) {
        // 子节点 parentAdcode 重定向
        Node patch = new Node();
        patch.setParentAdcode(newAdcode);
        nodeMapper.update(patch,
                new LambdaQueryWrapper<Node>().eq(Node::getParentAdcode, oldAdcode));
        // 自身改主键 — 删除再插入
        Node self = nodeMapper.selectById(oldAdcode);
        nodeMapper.deleteById(oldAdcode);
        self.setAdcode(newAdcode);
        nodeMapper.insert(self);
    }

    @Override
    @Transactional
    public List<NodeDTO> delete(String adcode) {
        if (Levels.ROOT_ADCODE.equals(adcode)) throw new BizException("不能删除根节点");
        Node n = nodeMapper.selectById(adcode);
        if (n == null) throw new BizException(404, "节点不存在");

        // 收集子孙
        List<String> toDel = new ArrayList<>();
        toDel.add(adcode);
        int i = 0;
        while (i < toDel.size()) {
            String cur = toDel.get(i++);
            List<Node> kids = nodeMapper.selectList(
                    new LambdaQueryWrapper<Node>().eq(Node::getParentAdcode, cur)
                            .select(Node::getAdcode));
            kids.forEach(k -> toDel.add(k.getAdcode()));
        }
        List<NodeDTO> deleted = new ArrayList<>();
        for (String ad : toDel) {
            Node x = nodeMapper.selectById(ad);
            if (x != null) deleted.add(toDTO(x));
        }
        nodeMapper.deleteByIds(toDel);
        return deleted;
    }

    @Override
    public Map<Integer, Long> countByLevel() {
        List<Node> all = nodeMapper.selectList(
                new LambdaQueryWrapper<Node>().select(Node::getLevel));
        Map<Integer, Long> r = new TreeMap<>();
        for (Node n : all) {
            r.merge(n.getLevel(), 1L, Long::sum);
        }
        return r;
    }

    @Override
    @Transactional
    public int bulkInsertIgnore(List<NodeDTO> nodes) {
        int c = 0;
        long now = System.currentTimeMillis();
        for (NodeDTO d : nodes) {
            if (nodeMapper.selectById(d.getAdcode()) != null) continue;
            Node n = new Node();
            n.setAdcode(d.getAdcode());
            n.setParentAdcode(d.getParentAdcode());
            n.setName(d.getName());
            n.setLevel(d.getLevel());
            n.setLng(orEmpty(d.getLng()));
            n.setLat(orEmpty(d.getLat()));
            n.setInfoJson(JSON.toJSONString(d.getInfo() == null ? Map.of() : d.getInfo()));
            n.setCategoriesJson(JSON.toJSONString(d.getCategories() == null ? Map.of() : d.getCategories()));
            n.setPhotosJson(JSON.toJSONString(d.getPhotos() == null ? List.of() : d.getPhotos()));
            n.setSortOrder(0);
            n.setCreatedAt(now);
            n.setUpdatedAt(now);
            nodeMapper.insert(n);
            c++;
        }
        return c;
    }

    /* ---------------- 工具 ---------------- */
    private NodeDTO toDTO(Node n) {
        NodeDTO d = new NodeDTO();
        d.setAdcode(n.getAdcode());
        d.setParentAdcode(n.getParentAdcode());
        d.setName(n.getName());
        d.setLevel(n.getLevel());
        d.setLng(orEmpty(n.getLng()));
        d.setLat(orEmpty(n.getLat()));
        d.setInfo(parseMap(n.getInfoJson()));
        d.setCategories(parseCats(n.getCategoriesJson()));
        d.setPhotos(parsePhotos(n.getPhotosJson()));
        d.setSortOrder(n.getSortOrder() == null ? 0 : n.getSortOrder());
        return d;
    }

    private static String orEmpty(String s) { return s == null ? "" : s; }

    private static Map<String, Object> parseMap(String s) {
        if (s == null || s.isBlank()) return new LinkedHashMap<>();
        try { return JSON.parseObject(s, new TypeReference<LinkedHashMap<String, Object>>(){}); }
        catch (Exception e) { return new LinkedHashMap<>(); }
    }

    private static Map<String, List<Map<String, Object>>> parseCats(String s) {
        if (s == null || s.isBlank()) return new LinkedHashMap<>();
        try { return JSON.parseObject(s, new TypeReference<>(){}); }
        catch (Exception e) { return new LinkedHashMap<>(); }
    }

    private static List<Map<String, Object>> parsePhotos(String s) {
        if (s == null || s.isBlank()) return new ArrayList<>();
        try { return JSON.parseObject(s, new TypeReference<>(){}); }
        catch (Exception e) { return new ArrayList<>(); }
    }
}

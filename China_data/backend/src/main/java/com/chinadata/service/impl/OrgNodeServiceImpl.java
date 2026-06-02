package com.chinadata.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chinadata.common.BizException;
import com.chinadata.dto.OrgNodeDTO;
import com.chinadata.dto.OrgNodeSaveDTO;
import com.chinadata.dto.OrgTreeDTO;
import com.chinadata.entity.OrgNode;
import com.chinadata.entity.OrgTree;
import com.chinadata.mapper.OrgNodeMapper;
import com.chinadata.mapper.OrgTreeMapper;
import com.chinadata.service.OrgNodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class OrgNodeServiceImpl implements OrgNodeService {

    private final OrgNodeMapper orgNodeMapper;
    private final OrgTreeMapper orgTreeMapper;

    @Override
    public List<OrgNodeDTO> getTree(String treeType) {
        List<OrgNode> all = orgNodeMapper.selectList(
                new LambdaQueryWrapper<OrgNode>()
                        .eq(OrgNode::getTreeType, treeType)
                        .orderByAsc(OrgNode::getSortOrder)
                        .orderByAsc(OrgNode::getId));
        return buildForest(all);
    }

    @Override
    public OrgNodeDTO getSubtree(Long rootId) {
        OrgNode root = orgNodeMapper.selectById(rootId);
        if (root == null) throw new BizException(404, "节点不存在");

        // 全表查同 treeType 的节点(SQLite 量级足够小)
        List<OrgNode> all = orgNodeMapper.selectList(
                new LambdaQueryWrapper<OrgNode>()
                        .eq(OrgNode::getTreeType, root.getTreeType())
                        .orderByAsc(OrgNode::getSortOrder)
                        .orderByAsc(OrgNode::getId));
        Map<Long, OrgNodeDTO> dict = new LinkedHashMap<>();
        for (OrgNode n : all) dict.put(n.getId(), toDTO(n));

        // BFS 收集 rootId 子树
        Set<Long> keep = new HashSet<>();
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(rootId);
        keep.add(rootId);
        while (!queue.isEmpty()) {
            Long cur = queue.poll();
            for (OrgNode n : all) {
                if (Objects.equals(n.getParentId(), cur) && !keep.contains(n.getId())) {
                    keep.add(n.getId());
                    queue.add(n.getId());
                }
            }
        }
        // 挂接子节点
        for (OrgNodeDTO d : dict.values()) {
            if (!keep.contains(d.getId())) continue;
            if (d.getParentId() != null && keep.contains(d.getParentId())
                    && dict.containsKey(d.getParentId())) {
                dict.get(d.getParentId()).getChildren().add(d);
            }
        }
        return dict.get(rootId);
    }

    @Override
    public OrgNodeDTO getOne(Long id) {
        OrgNode n = orgNodeMapper.selectById(id);
        return n == null ? null : toDTO(n);
    }

    @Override
    @Transactional
    public OrgNodeDTO create(OrgNodeSaveDTO dto) {
        if (dto.getName() == null || dto.getName().trim().isEmpty())
            throw new BizException("名称必填");
        if (dto.getTreeType() == null || dto.getTreeType().trim().isEmpty())
            throw new BizException("treeType 必填");
        if (dto.getParentId() != null) {
            OrgNode parent = orgNodeMapper.selectById(dto.getParentId());
            if (parent == null) throw new BizException("父节点不存在");
            if (!parent.getTreeType().equals(dto.getTreeType()))
                throw new BizException("treeType 与父节点不匹配");
        }
        long now = System.currentTimeMillis();
        OrgNode n = new OrgNode();
        n.setTreeType(dto.getTreeType());
        n.setParentId(dto.getParentId());
        n.setName(dto.getName().trim());
        n.setTitle(dto.getTitle());
        n.setDescription(dto.getDescription());
        n.setNodeType(dto.getNodeType() == null ? "node" : dto.getNodeType());
        n.setPhoto(dto.getPhoto());
        n.setHasCategories(Boolean.TRUE.equals(dto.getHasCategories()) ? 1 : 0);
        n.setExtraJson(dto.getExtras() == null ? "{}" : JSON.toJSONString(dto.getExtras()));
        n.setFieldsJson(dto.getFields() == null ? "[]" : JSON.toJSONString(dto.getFields()));
        n.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        n.setCreatedAt(now);
        n.setUpdatedAt(now);
        orgNodeMapper.insert(n);
        return toDTO(n);
    }

    @Override
    @Transactional
    public OrgNodeDTO update(Long id, OrgNodeSaveDTO dto) {
        OrgNode n = orgNodeMapper.selectById(id);
        if (n == null) throw new BizException(404, "节点不存在");
        if (dto.getName() != null) n.setName(dto.getName().trim());
        if (dto.getTitle() != null) n.setTitle(dto.getTitle());
        if (dto.getDescription() != null) n.setDescription(dto.getDescription());
        if (dto.getNodeType() != null) n.setNodeType(dto.getNodeType());
        if (dto.getPhoto() != null) n.setPhoto(dto.getPhoto());
        if (dto.getHasCategories() != null) n.setHasCategories(dto.getHasCategories() ? 1 : 0);
        if (dto.getExtras() != null) n.setExtraJson(JSON.toJSONString(dto.getExtras()));
        if (dto.getFields() != null) n.setFieldsJson(JSON.toJSONString(dto.getFields()));
        if (dto.getSortOrder() != null) n.setSortOrder(dto.getSortOrder());
        if (dto.getParentId() != null && !Objects.equals(dto.getParentId(), n.getParentId())) {
            if (Objects.equals(dto.getParentId(), id)) throw new BizException("不能将节点设为自己的父节点");
            n.setParentId(dto.getParentId());
        }
        n.setUpdatedAt(System.currentTimeMillis());
        orgNodeMapper.updateById(n);
        return toDTO(n);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        OrgNode n = orgNodeMapper.selectById(id);
        if (n == null) return;
        List<Long> toDel = new ArrayList<>();
        toDel.add(id);
        int i = 0;
        while (i < toDel.size()) {
            Long cur = toDel.get(i++);
            List<OrgNode> kids = orgNodeMapper.selectList(
                    new LambdaQueryWrapper<OrgNode>().eq(OrgNode::getParentId, cur).select(OrgNode::getId));
            kids.forEach(k -> toDel.add(k.getId()));
        }
        orgNodeMapper.deleteByIds(toDel);
    }

    /* ---------------- 工具 ---------------- */

    private List<OrgNodeDTO> buildForest(List<OrgNode> all) {
        Map<Long, OrgNodeDTO> dict = new LinkedHashMap<>();
        for (OrgNode n : all) dict.put(n.getId(), toDTO(n));
        List<OrgNodeDTO> roots = new ArrayList<>();
        for (OrgNodeDTO d : dict.values()) {
            if (d.getParentId() == null || !dict.containsKey(d.getParentId())) {
                roots.add(d);
            } else {
                dict.get(d.getParentId()).getChildren().add(d);
            }
        }
        return roots;
    }

    /* ============ 架构类型 CRUD ============ */
    @Override
    public List<OrgTree> listTrees() {
        return orgTreeMapper.selectList(
                new LambdaQueryWrapper<OrgTree>()
                        .orderByAsc(OrgTree::getSortOrder)
                        .orderByAsc(OrgTree::getCode));
    }

    @Override
    @Transactional
    public OrgTree saveTree(OrgTreeDTO dto) {
        if (dto.getCode() == null || dto.getCode().isBlank())
            throw new BizException("code 必填");
        if (dto.getName() == null || dto.getName().isBlank())
            throw new BizException("name 必填");
        long now = System.currentTimeMillis();
        OrgTree existed = orgTreeMapper.selectById(dto.getCode());
        if (existed != null) {
            existed.setName(dto.getName());
            existed.setIcon(dto.getIcon());
            existed.setDescription(dto.getDescription());
            existed.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
            existed.setUpdatedAt(now);
            orgTreeMapper.updateById(existed);
            return existed;
        }
        OrgTree t = new OrgTree();
        BeanUtils.copyProperties(dto, t);
        if (t.getSortOrder() == null) t.setSortOrder(0);
        t.setCreatedAt(now);
        t.setUpdatedAt(now);
        orgTreeMapper.insert(t);
        return t;
    }

    @Override
    @Transactional
    public void deleteTree(String code) {
        if (code == null || code.isBlank()) return;
        if ("gov".equals(code) || "person".equals(code))
            throw new BizException("内置架构「" + code + "」不可删除");
        orgTreeMapper.deleteById(code);
        // 级联清掉该 treeType 下的所有节点
        orgNodeMapper.delete(new LambdaQueryWrapper<OrgNode>().eq(OrgNode::getTreeType, code));
    }

    private OrgNodeDTO toDTO(OrgNode n) {
        OrgNodeDTO d = new OrgNodeDTO();
        d.setId(n.getId());
        d.setTreeType(n.getTreeType());
        d.setParentId(n.getParentId());
        d.setName(n.getName());
        d.setTitle(n.getTitle());
        d.setDescription(n.getDescription());
        d.setNodeType(n.getNodeType() == null ? "node" : n.getNodeType());
        d.setPhoto(n.getPhoto());
        d.setHasCategories(n.getHasCategories() != null && n.getHasCategories() == 1);
        d.setExtras(parseExtras(n.getExtraJson()));
        d.setFields(parseFields(n.getFieldsJson()));
        d.setSortOrder(n.getSortOrder() == null ? 0 : n.getSortOrder());
        return d;
    }

    private static java.util.Map<String, String> parseExtras(String s) {
        if (s == null || s.isBlank()) return new java.util.LinkedHashMap<>();
        try { return JSON.parseObject(s, new TypeReference<java.util.LinkedHashMap<String, String>>() {}); }
        catch (Exception e) { return new java.util.LinkedHashMap<>(); }
    }

    private static java.util.List<OrgNodeDTO.FieldDef> parseFields(String s) {
        if (s == null || s.isBlank()) return new java.util.ArrayList<>();
        try {
            // 新格式:[{name,hidden}, ...]
            return JSON.parseObject(s,
                    new TypeReference<java.util.ArrayList<OrgNodeDTO.FieldDef>>() {});
        } catch (Exception ignore) {
            // 老格式兼容:["名字","年龄"]
            try {
                java.util.List<String> simple = JSON.parseObject(s,
                        new TypeReference<java.util.ArrayList<String>>() {});
                java.util.List<OrgNodeDTO.FieldDef> out = new java.util.ArrayList<>();
                for (String name : simple) {
                    OrgNodeDTO.FieldDef f = new OrgNodeDTO.FieldDef();
                    f.setName(name);
                    f.setHidden(false);
                    out.add(f);
                }
                return out;
            } catch (Exception e2) {
                return new java.util.ArrayList<>();
            }
        }
    }
}

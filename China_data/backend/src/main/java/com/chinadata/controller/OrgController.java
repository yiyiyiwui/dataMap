package com.chinadata.controller;

import com.chinadata.common.R;
import com.chinadata.dto.OrgNodeDTO;
import com.chinadata.dto.OrgNodeSaveDTO;
import com.chinadata.dto.OrgTreeDTO;
import com.chinadata.entity.OrgTree;
import com.chinadata.service.OrgNodeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class OrgController {

    private final OrgNodeService orgService;

    /**
     * 拉取架构树:
     * - 不传 rootId:返回该 treeType 下所有 root + 子孙(List)
     * - 传 rootId:返回该节点及其子树(单个 OrgNodeDTO)
     */
    @GetMapping("/org/tree")
    public Object tree(@RequestParam(defaultValue = "gov") String type,
                       @RequestParam(required = false) Long rootId) {
        if (rootId != null) return orgService.getSubtree(rootId);
        return orgService.getTree(type);
    }

    @GetMapping("/org/node/{id}")
    public OrgNodeDTO one(@PathVariable Long id) {
        return orgService.getOne(id);
    }

    // ===== 后台 =====

    @PostMapping("/admin/org/node")
    public R<?> createNode(@Valid @RequestBody OrgNodeSaveDTO dto) {
        return R.ok(orgService.create(dto));
    }

    @PutMapping("/admin/org/node/{id}")
    public R<?> updateNode(@PathVariable Long id, @RequestBody OrgNodeSaveDTO dto) {
        return R.ok(orgService.update(id, dto));
    }

    @DeleteMapping("/admin/org/node/{id}")
    public R<?> deleteNode(@PathVariable Long id) {
        orgService.delete(id);
        return R.ok(Map.of("ok", true));
    }

    // ===== 架构类型管理 =====

    /** 前台 + 后台都用:列出所有架构类型 */
    @GetMapping("/org/trees")
    public List<OrgTree> listTrees() {
        return orgService.listTrees();
    }

    /** 后台:新建 / 更新架构类型 */
    @PostMapping("/admin/org/tree")
    public R<?> saveTree(@Valid @RequestBody OrgTreeDTO dto) {
        return R.ok(orgService.saveTree(dto));
    }

    /** 后台:删除架构类型(级联删除该类型下所有节点;gov/person 不可删) */
    @DeleteMapping("/admin/org/tree/{code}")
    public R<?> deleteTree(@PathVariable String code) {
        orgService.deleteTree(code);
        return R.ok(Map.of("ok", true));
    }
}

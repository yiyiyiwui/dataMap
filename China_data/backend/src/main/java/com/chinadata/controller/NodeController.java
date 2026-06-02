package com.chinadata.controller;

import com.chinadata.common.R;
import com.chinadata.dto.NodeDTO;
import com.chinadata.dto.NodeSaveDTO;
import com.chinadata.service.NodeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class NodeController {

    private final NodeService nodeService;

    @GetMapping("/tree")
    public Map<String, NodeDTO> tree() {
        return nodeService.getTree();
    }

    @GetMapping("/node/{adcode}")
    public NodeDTO get(@PathVariable String adcode) {
        return nodeService.getNode(adcode);
    }

    // ====== 后台 ======

    @PostMapping("/admin/node")
    public R<?> create(@Valid @RequestBody NodeSaveDTO dto) {
        NodeDTO n = nodeService.create(dto);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("ok", true);
        r.put("adcode", n.getAdcode());
        r.put("node", n);
        return R.ok(r);
    }

    @PutMapping("/admin/node/{adcode}")
    public R<?> update(@PathVariable String adcode, @RequestBody NodeSaveDTO dto) {
        NodeDTO n = nodeService.update(adcode, dto);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("ok", true);
        r.put("node", n);
        return R.ok(r);
    }

    @DeleteMapping("/admin/node/{adcode}")
    public R<?> delete(@PathVariable String adcode) {
        var deleted = nodeService.delete(adcode);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("ok", true);
        r.put("deleted_count", deleted.size());
        return R.ok(r);
    }
}

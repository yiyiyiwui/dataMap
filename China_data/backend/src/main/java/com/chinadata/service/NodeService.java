package com.chinadata.service;

import com.chinadata.dto.NodeDTO;
import com.chinadata.dto.NodeSaveDTO;

import java.util.List;
import java.util.Map;

public interface NodeService {

    /** 全树:{ "100000": {...children:{...}} } */
    Map<String, NodeDTO> getTree();

    NodeDTO getNode(String adcode);

    NodeDTO create(NodeSaveDTO dto);

    NodeDTO update(String adcode, NodeSaveDTO dto);

    /** 删除节点(级联子树),返回被删除节点的 photos 引用列表用于物理清理 */
    List<NodeDTO> delete(String adcode);

    Map<Integer, Long> countByLevel();

    /** 内部维护:批量插入(忽略冲突),返回插入数 */
    int bulkInsertIgnore(List<NodeDTO> nodes);
}

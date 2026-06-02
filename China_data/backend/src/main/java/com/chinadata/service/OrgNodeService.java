package com.chinadata.service;

import com.chinadata.dto.OrgNodeDTO;
import com.chinadata.dto.OrgNodeSaveDTO;
import com.chinadata.dto.OrgTreeDTO;
import com.chinadata.entity.OrgTree;

import java.util.List;

public interface OrgNodeService {

    /** 拿某 treeType 的所有顶层 root + 全部子孙 */
    List<OrgNodeDTO> getTree(String treeType);

    /** 架构类型列表(用于前台 segmented + 后台管理) */
    List<OrgTree> listTrees();

    /** 新建或更新架构类型 */
    OrgTree saveTree(OrgTreeDTO dto);

    /** 删除架构类型(连同该 treeType 下所有节点) */
    void deleteTree(String code);

    /** 拿指定节点的子树(包含该节点) */
    OrgNodeDTO getSubtree(Long rootId);

    /** 单节点详情(无 children) */
    OrgNodeDTO getOne(Long id);

    OrgNodeDTO create(OrgNodeSaveDTO dto);

    OrgNodeDTO update(Long id, OrgNodeSaveDTO dto);

    void delete(Long id);
}

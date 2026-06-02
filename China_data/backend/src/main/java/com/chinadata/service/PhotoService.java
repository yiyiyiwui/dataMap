package com.chinadata.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

public interface PhotoService {

    /** 上传照片,返回 { filename, original_name, size, mime, url } */
    Map<String, Object> upload(MultipartFile file);

    /** 物理 + db 删除 */
    void delete(String filename);
}

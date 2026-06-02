package com.chinadata.service.impl;

import com.chinadata.common.BizException;
import com.chinadata.config.AppProperties;
import com.chinadata.entity.Photo;
import com.chinadata.mapper.PhotoMapper;
import com.chinadata.service.PhotoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PhotoServiceImpl implements PhotoService {

    private static final Set<String> ALLOWED = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp", ".bmp");
    private static final SecureRandom RND = new SecureRandom();

    private final PhotoMapper photoMapper;
    private final AppProperties props;

    @Override
    public Map<String, Object> upload(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BizException("空文件");
        String origName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = extOf(origName).toLowerCase();
        if (!ALLOWED.contains(ext)) throw new BizException("不支持的格式:" + ext);

        File dir = new File(props.getStorage().getPhotoDir());
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException(500, "无法创建照片目录:" + dir.getAbsolutePath());
        }

        String fn = System.currentTimeMillis() + "_" + randHex(4) + ext;
        Path target = new File(dir, fn).toPath();
        try {
            Files.copy(file.getInputStream(), target);
        } catch (Exception e) {
            throw new BizException(500, "保存照片失败:" + e.getMessage());
        }
        long size;
        try { size = Files.size(target); } catch (Exception e) { size = file.getSize(); }

        Photo p = new Photo();
        p.setFilename(fn);
        p.setOriginalName(origName);
        p.setSize(size);
        p.setMime(file.getContentType() == null ? "application/octet-stream" : file.getContentType());
        p.setCreatedAt(System.currentTimeMillis());
        photoMapper.insert(p);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("filename", fn);
        r.put("original_name", origName);
        r.put("size", size);
        r.put("mime", p.getMime());
        r.put("url", "/msg/" + fn);
        return r;
    }

    @Override
    public void delete(String filename) {
        if (filename == null || filename.contains("..") || filename.contains("/") || filename.contains("\\"))
            return;
        File f = new File(props.getStorage().getPhotoDir(), filename);
        if (f.exists()) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
        photoMapper.deleteById(filename);
    }

    private static String extOf(String fn) {
        int i = fn.lastIndexOf('.');
        return i < 0 ? "" : fn.substring(i);
    }

    private static String randHex(int bytes) {
        byte[] b = new byte[bytes];
        RND.nextBytes(b);
        StringBuilder sb = new StringBuilder(bytes * 2);
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}

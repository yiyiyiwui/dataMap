package com.chinadata.controller;

import com.chinadata.common.R;
import com.chinadata.service.PhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PhotoController {

    private final PhotoService photoService;

    @PostMapping("/admin/photo")
    public R<?> upload(@RequestParam("file") MultipartFile file) {
        Map<String, Object> r = new LinkedHashMap<>(photoService.upload(file));
        r.put("ok", true);
        return R.ok(r);
    }

    @DeleteMapping("/admin/photo/{filename}")
    public R<?> delete(@PathVariable String filename) {
        photoService.delete(filename);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("ok", true);
        return R.ok(r);
    }
}

package com.photography.rental.controller;

import com.photography.rental.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
public class FileUploadController {

    @Value("${app.upload.path:./uploads/}")
    private String uploadDir;

    /**
     * 上传单张图片，返回文件访问路径
     * 例：/uploads/abc123.jpg
     */
    @PostMapping
    public Result<String> upload(@RequestParam("file")MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }

        String originalFilename = file.getOriginalFilename();
        String ext = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            ext = originalFilename.substring(originalFilename.lastIndexOf("."));

        }
        //只允许图片格式
        if (!ext.equalsIgnoreCase(".jpg") && !ext.equalsIgnoreCase(".jpeg")
                && !ext.equalsIgnoreCase("png") && !ext.equalsIgnoreCase(".gif")){
            return Result.error(400,"只支持 jpg/png/gif 格式的图片");
        }

        //生成唯一文件名，避免覆盖
        String savedName = UUID.randomUUID().toString().replace("-","") + ext;
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdir();
        }
        File dest = new File(dir,savedName);
        try {
            file.transferTo(dest);
        } catch (IOException e) {
            return Result.error("文件保存失败：" + e.getMessage());
        }

        //返回浏览器可直接访问的路径
        return Result.success("/uploads/" + savedName);
    }
}

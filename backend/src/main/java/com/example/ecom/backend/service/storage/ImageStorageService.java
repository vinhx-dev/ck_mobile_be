package com.example.ecom.backend.service.storage;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.example.ecom.backend.exception.ApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/** Upload ảnh lên Cloudinary, trả về link (secure_url). DB chỉ lưu link này. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImageStorageService {

    private final Cloudinary cloudinary;

    @Value("${cloudinary.folder:ecom}")
    private String baseFolder;

    /** @param subFolder ví dụ "products", "categories" */
    public String upload(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File tải lên phải là ảnh");
        }
        try {
            Map<?, ?> result = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                    "folder", baseFolder + "/" + subFolder,
                    "resource_type", "image"));
            return (String) result.get("secure_url");
        } catch (IOException | RuntimeException e) {
            log.error("Upload ảnh lên Cloudinary thất bại", e);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Không thể tải ảnh lên, vui lòng thử lại");
        }
    }
}

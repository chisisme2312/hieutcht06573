package com.luonvuituoi.shop.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Dịch vụ lưu trữ và xóa file ảnh upload ngoài classpath.
 */
public interface FileStorageService {

    /**
     * Lưu 1 file ảnh vào thư mục con (vd: "san-pham", "danh-gia", "tra-hang").
     * Trả về đường dẫn web dạng /uploads/<subDir>/<uuid>.<ext>.
     */
    String storeImage(MultipartFile file, String subDir);

    /**
     * Lưu danh sách nhiều file ảnh, có kiểm tra số lượng tối đa.
     */
    List<String> storeImages(List<MultipartFile> files, String subDir, int maxFiles);

    record MediaUploadResult(String loaiFile, String url) {
    }

    /**
     * Lưu danh sách nhiều file ảnh hoặc video bằng chứng (IMAGE / VIDEO).
     */
    List<MediaUploadResult> storeMediaFiles(List<MultipartFile> files, String subDir, int maxFiles);

    /**
     * Xóa file vật lý nếu url là file nội bộ thuộc /uploads/**.
     */
    void deleteIfLocalUpload(String webUrl);

    /**
     * Dọn danh sách file vật lý (thường dùng khi rollback transaction).
     */
    void deleteAllLocalUploads(List<String> webUrls);
}

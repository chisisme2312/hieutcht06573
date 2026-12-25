package com.luonvuituoi.shop.service.impl;

import com.luonvuituoi.shop.service.FileStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;

@Service
public class FileStorageServiceImpl implements FileStorageService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5MB cho ảnh
    private static final long MAX_VIDEO_SIZE_BYTES = 25L * 1024 * 1024; // 25MB cho video
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_VIDEO_EXTENSIONS = Set.of("mp4", "webm", "mov");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp"
    );
    private static final Set<String> ALLOWED_VIDEO_CONTENT_TYPES = Set.of(
            "video/mp4", "video/webm", "video/quicktime"
    );

    private final Path rootUploadPath;

    public FileStorageServiceImpl(@Value("${app.upload-dir:uploads}") String uploadDir) {
        this.rootUploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /**
     * Validate định dạng (đuôi file + Content-Type), dung lượng và lưu file ra thư mục ngoài classpath.
     */
    @Override
    public String storeImage(MultipartFile file, String subDir) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File ảnh tải lên không được rỗng!");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Ảnh [" + safeOriginalName(file) + "] vượt quá dung lượng tối đa 5MB!");
        }

        String cleanSubDir = sanitizeSubDir(subDir);
        String ext = extractAndValidateExtension(file);
        validateContentType(file, ext);

        String fileName = UUID.randomUUID() + "." + ext;
        Path targetDir = rootUploadPath.resolve(cleanSubDir).normalize();
        if (!targetDir.startsWith(rootUploadPath)) {
            throw new IllegalArgumentException("Đường dẫn lưu file không hợp lệ!");
        }

        try {
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(fileName).normalize();
            if (!targetFile.startsWith(targetDir)) {
                throw new IllegalArgumentException("Tên file không hợp lệ!");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + cleanSubDir + "/" + fileName;
        } catch (IOException e) {
            throw new RuntimeException("Không thể lưu file ảnh lên máy chủ: " + e.getMessage(), e);
        }
    }

    @Override
    public List<String> storeImages(List<MultipartFile> files, String subDir, int maxFiles) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        List<MultipartFile> nonEmpty = files.stream()
                .filter(f -> f != null && !f.isEmpty())
                .toList();
        if (nonEmpty.isEmpty()) {
            return List.of();
        }
        if (nonEmpty.size() > maxFiles) {
            throw new IllegalArgumentException("Chỉ được tải lên tối đa " + maxFiles + " ảnh mỗi lần!");
        }

        List<String> savedUrls = new ArrayList<>();
        try {
            for (MultipartFile file : nonEmpty) {
                savedUrls.add(storeImage(file, subDir));
            }
            return savedUrls;
        } catch (RuntimeException ex) {
            // Nếu có 1 file lỗi giữa chừng thì xóa các file đã ghi trước đó
            deleteAllLocalUploads(savedUrls);
            throw ex;
        }
    }

    @Override
    public List<MediaUploadResult> storeMediaFiles(List<MultipartFile> files, String subDir, int maxFiles) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        List<MultipartFile> nonEmpty = files.stream()
                .filter(f -> f != null && !f.isEmpty())
                .toList();
        if (nonEmpty.isEmpty()) {
            return List.of();
        }
        if (nonEmpty.size() > maxFiles) {
            throw new IllegalArgumentException("Chỉ được tải lên tối đa " + maxFiles + " tệp (ảnh/video)!");
        }

        List<MediaUploadResult> results = new ArrayList<>();
        List<String> savedUrls = new ArrayList<>();
        String cleanSubDir = sanitizeSubDir(subDir);
        try {
            for (MultipartFile file : nonEmpty) {
                String original = safeOriginalName(file);
                int dotIdx = original.lastIndexOf('.');
                if (dotIdx < 0 || dotIdx == original.length() - 1) {
                    throw new IllegalArgumentException("Tệp [" + original + "] phải có phần mở rộng hợp lệ!");
                }
                String ext = original.substring(dotIdx + 1).toLowerCase(Locale.ROOT);
                String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";

                if (ALLOWED_EXTENSIONS.contains(ext)) {
                    String url = storeImage(file, cleanSubDir);
                    savedUrls.add(url);
                    results.add(new MediaUploadResult("IMAGE", url));
                } else if (ALLOWED_VIDEO_EXTENSIONS.contains(ext)) {
                    if (file.getSize() > MAX_VIDEO_SIZE_BYTES) {
                        throw new IllegalArgumentException("Video [" + original + "] vượt quá dung lượng tối đa 25MB!");
                    }
                    if (!ALLOWED_VIDEO_CONTENT_TYPES.contains(contentType)) {
                        throw new IllegalArgumentException("Loại nội dung tệp không hợp lệ (" + contentType + ") cho video ." + ext + "!");
                    }
                    String fileName = UUID.randomUUID() + "." + ext;
                    Path targetDir = rootUploadPath.resolve(cleanSubDir).normalize();
                    Files.createDirectories(targetDir);
                    Path targetFile = targetDir.resolve(fileName).normalize();
                    if (!targetFile.startsWith(targetDir)) {
                        throw new IllegalArgumentException("Tên tệp không hợp lệ!");
                    }
                    try (InputStream in = file.getInputStream()) {
                        Files.copy(in, targetFile, StandardCopyOption.REPLACE_EXISTING);
                    }
                    String url = "/uploads/" + cleanSubDir + "/" + fileName;
                    savedUrls.add(url);
                    results.add(new MediaUploadResult("VIDEO", url));
                } else {
                    throw new IllegalArgumentException("Định dạng [" + ext + "] không được hỗ trợ! Chỉ chấp nhận ảnh (jpg, png, webp) hoặc video (mp4, webm, mov).");
                }
            }
            return results;
        } catch (IOException ex) {
            deleteAllLocalUploads(savedUrls);
            throw new RuntimeException("Không thể lưu tệp bằng chứng lên máy chủ: " + ex.getMessage(), ex);
        } catch (RuntimeException ex) {
            deleteAllLocalUploads(savedUrls);
            throw ex;
        }
    }

    /**
     * Xóa file vật lý nếu đường dẫn bắt đầu bằng /uploads/ và nằm an toàn trong rootUploadPath.
     */
    @Override
    public void deleteIfLocalUpload(String webUrl) {
        if (webUrl == null || webUrl.isBlank()) return;
        String trimmed = webUrl.trim();
        if (!trimmed.startsWith("/uploads/")) return;

        String relative = trimmed.substring("/uploads/".length()).replace("\\", "/");
        if (relative.isBlank() || relative.contains("..")) return;

        try {
            Path target = rootUploadPath.resolve(relative).normalize();
            if (target.startsWith(rootUploadPath)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
        }
    }

    @Override
    public void deleteAllLocalUploads(List<String> webUrls) {
        if (webUrls == null) return;
        for (String url : webUrls) {
            deleteIfLocalUpload(url);
        }
    }

    private String sanitizeSubDir(String subDir) {
        if (subDir == null || subDir.isBlank()) {
            return "chung";
        }
        String clean = subDir.trim().replaceAll("[^a-zA-Z0-9_-]", "");
        return clean.isEmpty() ? "chung" : clean;
    }

    private String extractAndValidateExtension(MultipartFile file) {
        String original = safeOriginalName(file);
        int dotIdx = original.lastIndexOf('.');
        if (dotIdx < 0 || dotIdx == original.length() - 1) {
            throw new IllegalArgumentException("File ảnh [" + original + "] phải có phần mở rộng hợp lệ (.jpg, .jpeg, .png, .webp)!");
        }
        String ext = original.substring(dotIdx + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Định dạng ảnh [" + ext + "] không được hỗ trợ! Chỉ chấp nhận jpg, jpeg, png, webp.");
        }
        return ext;
    }

    private void validateContentType(MultipartFile file, String ext) {
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Loại nội dung tệp không hợp lệ (" + contentType + ") cho ảnh ." + ext + "!");
        }
    }

    private String safeOriginalName(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name == null) return "image";
        return Paths.get(name).getFileName().toString();
    }
}

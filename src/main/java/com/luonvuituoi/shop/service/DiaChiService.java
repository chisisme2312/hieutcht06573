package com.luonvuituoi.shop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.luonvuituoi.shop.entity.DiaChi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DiaChiService {

    private final ObjectMapper objectMapper;

    private volatile List<Map<String, String>> provincesCache;
    private final Map<String, List<Map<String, String>>> districtsCache = new ConcurrentHashMap<>();
    private final Map<String, List<Map<String, String>>> wardsCache = new ConcurrentHashMap<>();

    /**
     * Hàm ghép chuỗi địa chỉ dùng chung toàn hệ thống:
     * Bỏ phần rỗng, cắt khoảng trắng và dấu phẩy thừa, nối bằng ", " đúng chuẩn.
     */
    public static String formatFullAddress(String duong, String xaPhuong, String quanHuyen, String tinhThanhPho) {
        List<String> parts = new ArrayList<>(4);
        for (String raw : new String[]{duong, xaPhuong, quanHuyen, tinhThanhPho}) {
            if (raw != null) {
                // Loại bỏ dấu phẩy thừa ở đầu/cuối hoặc lặp nhiều dấu phẩy liên tiếp
                String cleaned = raw.trim()
                        .replaceAll(",+", ",")
                        .replaceAll("^[,\\s]+|[,\\s]+$", "")
                        .replaceAll("\\s*,\\s*", ", ");
                if (!cleaned.isBlank()) {
                    parts.add(cleaned);
                }
            }
        }
        return String.join(", ", parts);
    }

    public static String formatFullAddress(DiaChi dc) {
        if (dc == null) return "";
        return formatFullAddress(dc.getDuong(), dc.getXaPhuong(), dc.getQuanHuyen(), dc.getTinhThanhPho());
    }

    public static String normalizeAddressString(String fullAddress) {
        if (fullAddress == null) return "";
        return Arrays.stream(fullAddress.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .collect(Collectors.joining(", "));
    }

    public List<Map<String, String>> getProvinces() {
        if (provincesCache == null) {
            synchronized (this) {
                if (provincesCache == null) {
                    provincesCache = loadJsonList("static/data/vn/provinces.json");
                }
            }
        }
        return provincesCache;
    }

    public List<Map<String, String>> getDistricts(String provinceCode) {
        if (provinceCode == null || provinceCode.isBlank()) return List.of();
        return districtsCache.computeIfAbsent(provinceCode.trim(),
                code -> loadJsonList("static/data/vn/districts/" + code + ".json"));
    }

    public List<Map<String, String>> getWards(String districtCode) {
        if (districtCode == null || districtCode.isBlank()) return List.of();
        return wardsCache.computeIfAbsent(districtCode.trim(),
                code -> loadJsonList("static/data/vn/wards/" + code + ".json"));
    }

    /**
     * Kiểm tra tính hợp lệ phân cấp Tỉnh -> Quận -> Phường từ dữ liệu JSON cục bộ.
     * Trả về thông báo lỗi theo tên trường nếu không hợp lệ, hoặc map rỗng nếu hợp lệ.
     */
    public Map<String, String> validateAdministrativeHierarchy(String tinhName, String quanName, String phuongName) {
        Map<String, String> errors = new LinkedHashMap<>();

        Optional<Map<String, String>> provinceOpt = findByName(getProvinces(), tinhName);
        if (provinceOpt.isEmpty()) {
            errors.put("tinhThanhPho", "Tỉnh/Thành phố không hợp lệ!");
            return errors;
        }

        String provinceCode = provinceOpt.get().get("code");
        Optional<Map<String, String>> districtOpt = findByName(getDistricts(provinceCode), quanName);
        if (districtOpt.isEmpty()) {
            errors.put("quanHuyen", "Quận/Huyện không thuộc Tỉnh/Thành phố đã chọn!");
            return errors;
        }

        String districtCode = districtOpt.get().get("code");
        Optional<Map<String, String>> wardOpt = findByName(getWards(districtCode), phuongName);
        if (wardOpt.isEmpty()) {
            errors.put("xaPhuong", "Phường/Xã không thuộc Quận/Huyện đã chọn!");
        }

        return errors;
    }

    private Optional<Map<String, String>> findByName(List<Map<String, String>> items, String targetName) {
        if (targetName == null || targetName.isBlank()) return Optional.empty();
        String target = targetName.trim();
        return items.stream()
                .filter(item -> target.equalsIgnoreCase(item.get("name")))
                .findFirst();
    }

    private List<Map<String, String>> loadJsonList(String classpathLocation) {
        try {
            ClassPathResource resource = new ClassPathResource(classpathLocation);
            if (!resource.exists()) return List.of();
            try (InputStream is = resource.getInputStream()) {
                return objectMapper.readValue(is, new TypeReference<>() {});
            }
        } catch (Exception e) {
            log.warn("Không thể đọc dữ liệu hành chính tại {}: {}", classpathLocation, e.getMessage());
            return List.of();
        }
    }
}

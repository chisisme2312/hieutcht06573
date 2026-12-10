package com.luonvuituoi.shop.controller.admin;

import com.luonvuituoi.shop.entity.Anh;
import com.luonvuituoi.shop.entity.SanPham;
import com.luonvuituoi.shop.entity.SanPhamChiTiet;
import com.luonvuituoi.shop.service.FileStorageService;
import com.luonvuituoi.shop.service.SanPhamChiTietService;
import com.luonvuituoi.shop.service.SanPhamService;
import com.luonvuituoi.shop.service.ThuocTinhService;
import com.luonvuituoi.shop.util.DatabaseFontFixer;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/admin/san-pham")
@RequiredArgsConstructor
public class SanPhamAdminController {

    private final SanPhamService sanPhamService;
    private final SanPhamChiTietService sanPhamChiTietService;
    private final ThuocTinhService thuocTinhService;
    private final DatabaseFontFixer databaseFontFixer;
    private final FileStorageService fileStorageService;

    // Tự động làm sạch dấu phẩy, chấm, khoảng cách khi bind dữ liệu sang BigDecimal (Giá tiền)
    @InitBinder
    public void initBinder(org.springframework.web.bind.WebDataBinder binder) {
        binder.registerCustomEditor(BigDecimal.class, new java.beans.PropertyEditorSupport() {
            @Override
            public void setAsText(String text) {
                if (text == null || text.trim().isEmpty()) {
                    setValue(null);
                } else {
                    String clean = text.replaceAll("[,.\\s]", "");
                    setValue(clean.isEmpty() ? BigDecimal.ZERO : new BigDecimal(clean));
                }
            }
        });
    }

    // 1.0 Endpoint Sửa Font tiếng Việt Unicode cho toàn bộ sản phẩm
    @GetMapping("/sua-font")
    public String suaFont(RedirectAttributes ra) {
        databaseFontFixer.fixProductNames();
        ra.addFlashAttribute("thongBao", "Đã cập nhật lại toàn bộ font chữ tiếng Việt chuẩn Unicode cho sản phẩm!");
        return "redirect:/admin/san-pham";
    }

    // 1. Danh sách sản phẩm (Phân trang & Lọc đa tiêu chí)
    @GetMapping
    public String danhSachSanPham(@RequestParam(value = "keyword", required = false) String keyword,
                                  @RequestParam(value = "loaiSanPhamId", required = false) Integer loaiSanPhamId,
                                  @RequestParam(value = "trangThai", required = false) Boolean trangThai,
                                  @RequestParam(value = "page", defaultValue = "0") int page,
                                  @RequestParam(value = "size", defaultValue = "8") int size,
                                  Model model) {
        page = Math.max(0, page);
        size = Math.min(100, Math.max(1, size));
        Page<SanPham> pageSanPham = sanPhamService.filterSanPham(keyword, loaiSanPhamId, trangThai, page, size);

        model.addAttribute("pageSanPham", pageSanPham);
        model.addAttribute("danhSach", pageSanPham.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", pageSanPham.getTotalPages());
        model.addAttribute("totalItems", pageSanPham.getTotalElements());
        model.addAttribute("pageSize", size);

        // Giữ lại bộ lọc
        model.addAttribute("keyword", keyword);
        model.addAttribute("loaiSanPhamId", loaiSanPhamId);
        model.addAttribute("trangThai", trangThai);

        // Đổ danh sách loại áo cho dropdown lọc
        model.addAttribute("listLoaiSanPham", thuocTinhService.getAllLoaiSanPham());

        return "admin/san-pham/index";
    }

    // 1.1 Bật / Tắt trạng thái kinh doanh nhanh
    @PostMapping("/doi-trang-thai/{id}")
    public String doiTrangThai(@PathVariable("id") Integer id, RedirectAttributes ra) {
        var spOpt = sanPhamService.getById(id);
        if (spOpt.isPresent()) {
            SanPham sp = spOpt.get();
            boolean trangThaiMoi = !Boolean.TRUE.equals(sp.getTrangThai());
            sp.setTrangThai(trangThaiMoi);
            sanPhamService.save(sp);
            sanPhamService.dongBoTrangThaiBienThe(sp.getId(), trangThaiMoi);
            ra.addFlashAttribute("thongBao", "Đã chuyển trạng thái mẫu áo [" + sp.getTenSanPham() + "] thành: " 
                    + (trangThaiMoi ? "🟢 Đang kinh doanh" : "⚪ Ngừng kinh doanh"));
        }
        return "redirect:/admin/san-pham";
    }

    // 1.2 Xuất toàn bộ danh sách sản phẩm ra Excel (.xlsx)
    @GetMapping("/xuat-excel")
    public void xuatExcel(HttpServletResponse response) throws IOException {
        List<SanPham> danhSach = sanPhamService.getAll();

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        String headerValue = "attachment; filename=Danh_Sach_San_Pham_LuonVuiTuoi_" + System.currentTimeMillis() + ".xlsx";
        response.setHeader("Content-Disposition", headerValue);

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Danh Sách Mẫu Áo");

            // Style Tiêu Đề Chính
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 15);
            titleFont.setColor(IndexedColors.DARK_BLUE.getIndex());

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.CENTER);

            // Style Header Bảng
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerFont.setFontHeightInPoints((short) 10);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_80_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);

            // Style Dòng Dữ Liệu
            CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setBorderBottom(BorderStyle.THIN);
            dataStyle.setBorderTop(BorderStyle.THIN);
            dataStyle.setBorderRight(BorderStyle.THIN);
            dataStyle.setBorderLeft(BorderStyle.THIN);
            dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            CellStyle centerStyle = workbook.createCellStyle();
            centerStyle.cloneStyleFrom(dataStyle);
            centerStyle.setAlignment(HorizontalAlignment.CENTER);

            // Dòng Tiêu Đề
            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("BÁO CÁO DANH SÁCH MẪU ÁO - LUÔN VUI TƯƠI SHOP");
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 8));

            // Dòng Tiêu Đề Cột
            String[] headers = {"STT", "Mã Sản Phẩm", "Tên Mẫu Áo", "Loại Áo", "Chất Liệu", "Nhà Cung Cấp", "Số Biến Thể", "Tổng Tồn Kho", "Trạng Thái"};
            Row headerRow = sheet.createRow(2);
            headerRow.setHeightInPoints(24);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Dữ Liệu Các Dòng
            int rowIdx = 3;
            int stt = 1;
            for (SanPham sp : danhSach) {
                Row row = sheet.createRow(rowIdx++);
                row.setHeightInPoints(20);

                Cell c0 = row.createCell(0);
                c0.setCellValue(stt++);
                c0.setCellStyle(centerStyle);

                Cell c1 = row.createCell(1);
                c1.setCellValue(sp.getMaSanPham() != null ? sp.getMaSanPham() : "");
                c1.setCellStyle(centerStyle);

                Cell c2 = row.createCell(2);
                c2.setCellValue(sp.getTenSanPham() != null ? sp.getTenSanPham() : "");
                c2.setCellStyle(dataStyle);

                Cell c3 = row.createCell(3);
                c3.setCellValue(sp.getLoaiSanPham() != null ? sp.getLoaiSanPham().getTenLoaiSanPham() : "-");
                c3.setCellStyle(dataStyle);

                Cell c4 = row.createCell(4);
                c4.setCellValue(sp.getChatLieu() != null ? sp.getChatLieu().getTenChatLieu() : "-");
                c4.setCellStyle(dataStyle);

                Cell c5 = row.createCell(5);
                c5.setCellValue(sp.getNhaCungCap() != null ? sp.getNhaCungCap().getTenNhaCungCap() : "-");
                c5.setCellStyle(dataStyle);

                int soBienThe = (sp.getDanhSachChiTiet() != null) ? sp.getDanhSachChiTiet().size() : 0;
                int tongTon = 0;
                if (sp.getDanhSachChiTiet() != null) {
                    for (SanPhamChiTiet ct : sp.getDanhSachChiTiet()) {
                        if (ct.getSoLuongTon() != null) {
                            tongTon += ct.getSoLuongTon();
                        }
                    }
                }

                Cell c6 = row.createCell(6);
                c6.setCellValue(soBienThe);
                c6.setCellStyle(centerStyle);

                Cell c7 = row.createCell(7);
                c7.setCellValue(tongTon);
                c7.setCellStyle(centerStyle);

                Cell c8 = row.createCell(8);
                c8.setCellValue(Boolean.TRUE.equals(sp.getTrangThai()) ? "Đang kinh doanh" : "Ngừng bán");
                c8.setCellStyle(centerStyle);
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.max(sheet.getColumnWidth(i) + 1200, 3200));
            }

            workbook.write(response.getOutputStream());
        }
    }

    // 2. Form Thêm Mẫu Áo Mới
    @GetMapping("/them-moi")
    public String formThemMoi(Model model) {
        model.addAttribute("sanPham", new SanPham());
        model.addAttribute("isEdit", false);
        
        model.addAttribute("listMauSac", thuocTinhService.getAllMauSac());
        model.addAttribute("listKichThuoc", thuocTinhService.getAllKichThuoc());
        model.addAttribute("listChatLieu", thuocTinhService.getAllChatLieu());
        model.addAttribute("listLoaiSanPham", thuocTinhService.getAllLoaiSanPham());
        model.addAttribute("listNhaCungCap", thuocTinhService.getAllNhaCungCap());

        return "admin/san-pham/form";
    }

    // 3. Form Chỉnh Sửa Mẫu Áo
    @GetMapping("/chinh-sua/{id}")
    public String formChinhSua(@PathVariable("id") Integer id, Model model, RedirectAttributes ra) {
        var spOpt = sanPhamService.getById(id);
        if (spOpt.isEmpty()) {
            ra.addFlashAttribute("loi", "Không tìm thấy mẫu áo cần sửa!");
            return "redirect:/admin/san-pham";
        }

        model.addAttribute("sanPham", spOpt.get());
        model.addAttribute("isEdit", true);
        
        model.addAttribute("listMauSac", thuocTinhService.getAllMauSac());
        model.addAttribute("listKichThuoc", thuocTinhService.getAllKichThuoc());
        model.addAttribute("listChatLieu", thuocTinhService.getAllChatLieu());
        model.addAttribute("listLoaiSanPham", thuocTinhService.getAllLoaiSanPham());
        model.addAttribute("listNhaCungCap", thuocTinhService.getAllNhaCungCap());

        return "admin/san-pham/form";
    }

    // 4. Lưu / Cập nhật mẫu áo (kèm upload tối đa 8 ảnh trong cùng transaction)
    @PostMapping("/luu")
    @Transactional(rollbackFor = Exception.class)
    public String luuSanPham(@ModelAttribute("sanPham") SanPham sanPham,
                             @RequestParam(value = "mauSacIds", required = false) List<Integer> mauSacIds,
                             @RequestParam(value = "kichThuocIds", required = false) List<Integer> kichThuocIds,
                             @RequestParam(value = "giaBan", required = false) String giaBanStr,
                             @RequestParam(value = "giaBanBanDau", required = false) String giaBanBanDauStr,
                             @RequestParam(value = "soLuongTon", required = false) Integer soLuongTon,
                             @RequestParam(value = "customVariantMauSacId", required = false) List<Integer> customVariantMauSacIds,
                             @RequestParam(value = "customVariantKichThuocId", required = false) List<Integer> customVariantKichThuocIds,
                             @RequestParam(value = "customVariantGiaBan", required = false) List<String> customVariantGiaBans,
                             @RequestParam(value = "customVariantGiaGoc", required = false) List<String> customVariantGiaGocs,
                             @RequestParam(value = "customVariantSoLuongTon", required = false) List<Integer> customVariantSoLuongTons,
                             @RequestParam(value = "anhFiles", required = false) List<MultipartFile> anhFiles,
                             RedirectAttributes ra) {
        List<String> uploadedUrls = new ArrayList<>();
        try {
            if (sanPham.getMaSanPham() == null || sanPham.getMaSanPham().trim().isEmpty()) {
                ra.addFlashAttribute("loi", "Mã sản phẩm không được để trống!");
                return "redirect:/admin/san-pham";
            }
            if (sanPham.getTenSanPham() == null || sanPham.getTenSanPham().trim().isEmpty()) {
                ra.addFlashAttribute("loi", "Tên sản phẩm không được để trống!");
                return "redirect:/admin/san-pham";
            }
            sanPham.setMaSanPham(sanPham.getMaSanPham().trim());
            sanPham.setTenSanPham(sanPham.getTenSanPham().trim());

            // Chỉ gán cổ áo mặc định khi thêm mới (hoặc khi sản phẩm cũ chưa có cổ áo)
            if (sanPham.getId() == null && (sanPham.getCoAo() == null || sanPham.getCoAo().getId() == null)) {
                var listCoAo = thuocTinhService.getAllCoAo();
                if (!listCoAo.isEmpty()) {
                    sanPham.setCoAo(listCoAo.get(0));
                }
            }

            BigDecimal giaBan = BigDecimal.ZERO;
            if (giaBanStr != null && !giaBanStr.trim().isEmpty()) {
                String clean = giaBanStr.replaceAll("[,.\\s]", "");
                if (!clean.isEmpty()) {
                    giaBan = new BigDecimal(clean);
                }
            }
            if (giaBan.compareTo(BigDecimal.ZERO) < 0) {
                ra.addFlashAttribute("loi", "Giá bán không được nhỏ hơn 0!");
                return "redirect:/admin/san-pham";
            }
            if (soLuongTon != null && soLuongTon < 0) {
                ra.addFlashAttribute("loi", "Số lượng tồn không được nhỏ hơn 0!");
                return "redirect:/admin/san-pham";
            }
            BigDecimal giaBanBanDau = giaBan;
            if (giaBanBanDauStr != null && !giaBanBanDauStr.trim().isEmpty()) {
                String clean = giaBanBanDauStr.replaceAll("[,.\\s]", "");
                if (!clean.isEmpty()) {
                    giaBanBanDau = new BigDecimal(clean);
                }
            }

            // Lưu file ảnh vật lý trước nếu có upload (validate định dạng, dung lượng <= 5MB, tối đa 8 ảnh)
            uploadedUrls = fileStorageService.storeImages(anhFiles, "san-pham", 8);

            SanPham savedProduct = null;
            if (sanPham.getId() != null) {
                var spCuOpt = sanPhamService.getById(sanPham.getId());
                if (spCuOpt.isPresent()) {
                    var spCu = spCuOpt.get();
                    spCu.setMaSanPham(sanPham.getMaSanPham());
                    spCu.setTenSanPham(sanPham.getTenSanPham());
                    spCu.setLoaiSanPham(sanPham.getLoaiSanPham());
                    spCu.setNhaCungCap(sanPham.getNhaCungCap());
                    spCu.setChatLieu(sanPham.getChatLieu());
                    spCu.setMoTa(sanPham.getMoTa());
                    
                    boolean trangThaiMoi = Boolean.TRUE.equals(sanPham.getTrangThai());
                    spCu.setTrangThai(trangThaiMoi);
                    if (sanPham.getCoAo() != null && sanPham.getCoAo().getId() != null) {
                        spCu.setCoAo(sanPham.getCoAo());
                    } else if (spCu.getCoAo() == null) {
                        var listCoAo = thuocTinhService.getAllCoAo();
                        if (!listCoAo.isEmpty()) {
                            spCu.setCoAo(listCoAo.get(0));
                        }
                    }
                    savedProduct = sanPhamService.save(spCu);

                    // Đồng bộ trạng thái mẫu áo sang tất cả biến thể con
                    sanPhamService.dongBoTrangThaiBienThe(spCu.getId(), trangThaiMoi);

                    ra.addFlashAttribute("thongBao", "Cập nhật thông tin mẫu áo và đồng bộ trạng thái biến thể thành công!");
                }
            } else {
                // Kiểm tra nếu có danh sách biến thể tùy chỉnh chi tiết từ giao diện
                if (customVariantMauSacIds != null && !customVariantMauSacIds.isEmpty()) {
                    List<BigDecimal> listGiaBan = new ArrayList<>();
                    if (customVariantGiaBans != null) {
                        for (String s : customVariantGiaBans) {
                            String clean = (s != null) ? s.replaceAll("[,.\\s]", "") : "";
                            listGiaBan.add(!clean.isEmpty() ? new BigDecimal(clean) : BigDecimal.ZERO);
                        }
                    }
                    List<BigDecimal> listGiaGoc = new ArrayList<>();
                    if (customVariantGiaGocs != null) {
                        for (String s : customVariantGiaGocs) {
                            String clean = (s != null) ? s.replaceAll("[,.\\s]", "") : "";
                            listGiaGoc.add(!clean.isEmpty() ? new BigDecimal(clean) : BigDecimal.ZERO);
                        }
                    }
                    savedProduct = sanPhamService.saveWithCustomVariants(sanPham, customVariantMauSacIds, customVariantKichThuocIds, listGiaBan, listGiaGoc, customVariantSoLuongTons);
                    ra.addFlashAttribute("thongBao", "Thêm mẫu áo và tùy chỉnh " + customVariantMauSacIds.size() + " biến thể thành công!");
                } else {
                    savedProduct = sanPhamService.saveWithVariants(sanPham, mauSacIds, kichThuocIds, giaBan, giaBanBanDau, soLuongTon);
                    ra.addFlashAttribute("thongBao", "Thêm mẫu áo và tạo biến thể thành công!");
                }
            }

            // Lưu các dòng bảng [anh] gắn với sản phẩm vừa lưu
            if (savedProduct != null && !uploadedUrls.isEmpty()) {
                for (String url : uploadedUrls) {
                    sanPhamChiTietService.saveAnh(Anh.builder()
                            .sanPham(savedProduct)
                            .anhUrl(url)
                            .trangThai(true)
                            .build());
                }
            }
        } catch (Exception e) {
            // Dọn file vật lý đã ghi nếu có lỗi DB hoặc lỗi xử lý
            fileStorageService.deleteAllLocalUploads(uploadedUrls);
            org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            String msg = e.getMessage();
            if (msg != null && (msg.contains("duplicate") || msg.contains("UNIQUE") || msg.contains("ma_san_pham"))) {
                ra.addFlashAttribute("loi", "Mã sản phẩm [" + sanPham.getMaSanPham() + "] đã tồn tại, vui lòng nhập mã khác!");
            } else {
                ra.addFlashAttribute("loi", "Có lỗi xảy ra: " + e.getMessage());
            }
        }
        return "redirect:/admin/san-pham";
    }

    // 5. Ngừng kinh doanh / Xóa mềm mẫu áo
    @PostMapping("/xoa/{id}")
    public String xoaSanPham(@PathVariable("id") Integer id, RedirectAttributes ra) {
        try {
            sanPhamService.delete(id);
            ra.addFlashAttribute("thongBao", "Đã chuyển mẫu áo sang trạng thái Ngừng kinh doanh an toàn (bảo toàn lịch sử đơn hàng)!");
        } catch (Exception e) {
            ra.addFlashAttribute("loi", "Có lỗi xảy ra: " + e.getMessage());
        }
        return "redirect:/admin/san-pham";
    }

    // 6. QUẢN LÝ BIẾN THỂ CHI TIẾT (SIZE, MÀU, KHO, GIÁ, ALBUM ẢNH)
    @GetMapping("/bien-the/{id}")
    public String quanLyBienThe(@PathVariable("id") Integer id, Model model, RedirectAttributes ra) {
        var spOpt = sanPhamService.getById(id);
        if (spOpt.isEmpty()) {
            ra.addFlashAttribute("loi", "Không tìm thấy mẫu áo!");
            return "redirect:/admin/san-pham";
        }

        SanPham sp = spOpt.get();
        model.addAttribute("sanPham", sp);
        model.addAttribute("listBienThe", sanPhamChiTietService.getBySanPhamId(id));
        model.addAttribute("listAnh", sanPhamChiTietService.getAnhBySanPhamId(id));

        model.addAttribute("listMauSac", thuocTinhService.getAllMauSac());
        model.addAttribute("listKichThuoc", thuocTinhService.getAllKichThuoc());
        model.addAttribute("bienTheMoi", new SanPhamChiTiet());
        model.addAttribute("anhMoi", new Anh());

        return "admin/san-pham/bien-the";
    }

    // 7. Thêm hoặc Sửa 1 Biến Thể Chi Tiết
    @PostMapping("/bien-the/luu")
    public String luuBienThe(@ModelAttribute("bienTheMoi") SanPhamChiTiet chiTiet,
                             @RequestParam("sanPhamId") Integer sanPhamId,
                             RedirectAttributes ra) {
        try {
            var spOpt = sanPhamService.getById(sanPhamId);
            if (spOpt.isPresent()) {
                chiTiet.setSanPham(spOpt.get());
                
                // Nạp thực thể MauSac và KichThuoc đầy đủ
                if (chiTiet.getMauSac() != null && chiTiet.getMauSac().getId() != null) {
                    thuocTinhService.getMauSacById(chiTiet.getMauSac().getId()).ifPresent(chiTiet::setMauSac);
                }
                if (chiTiet.getKichThuoc() != null && chiTiet.getKichThuoc().getId() != null) {
                    thuocTinhService.getKichThuocById(chiTiet.getKichThuoc().getId()).ifPresent(chiTiet::setKichThuoc);
                }

                int tonKho = chiTiet.getSoLuongTon() != null ? chiTiet.getSoLuongTon() : 10;
                if (tonKho < 0) {
                    ra.addFlashAttribute("loi", "Số lượng tồn không được âm!");
                    return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
                }
                if (chiTiet.getGiaBan() != null && chiTiet.getGiaBan().compareTo(BigDecimal.ZERO) < 0) {
                    ra.addFlashAttribute("loi", "Giá bán không được âm!");
                    return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
                }
                chiTiet.setSoLuongTon(tonKho);

                // Logic hết hàng số lượng = 0 auto ngừng hoạt động, hoặc cha ngừng kinh doanh thì con cũng ngừng
                boolean statusMoi = Boolean.TRUE.equals(spOpt.get().getTrangThai()) && (tonKho > 0);
                chiTiet.setTrangThai(statusMoi);
                
                // Tránh lỗi null cột gia_ban_ban_dau
                if (chiTiet.getGiaBanBanDau() == null) {
                    chiTiet.setGiaBanBanDau(chiTiet.getGiaBan() != null ? chiTiet.getGiaBan() : BigDecimal.ZERO);
                }
                if (chiTiet.getGiaBan() == null) {
                    chiTiet.setGiaBan(BigDecimal.ZERO);
                }
                
                if (chiTiet.getMaSanPhamChiTiet() == null || chiTiet.getMaSanPhamChiTiet().trim().isEmpty()) {
                    chiTiet.setMaSanPhamChiTiet(spOpt.get().getMaSanPham() + "-" + chiTiet.getMauSac().getId() + "-" + chiTiet.getKichThuoc().getId());
                }
                sanPhamChiTietService.save(chiTiet);
                ra.addFlashAttribute("thongBao", "Lưu biến thể áo thành công!");
            }
        } catch (Exception e) {
            String msg = e.getMessage();
            if (msg != null && (msg.contains("duplicate") || msg.contains("UNIQUE") || msg.contains("ma_san_pham_chi_tiet"))) {
                ra.addFlashAttribute("loi", "Biến thể với Màu sắc và Size này đã tồn tại!");
            } else {
                ra.addFlashAttribute("loi", "Lỗi lưu biến thể: " + e.getMessage());
            }
        }
        return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
    }

    // 7.1 Cập nhật thông tin 1 biến thể chi tiết (Màu, Size, Giá, Tồn kho, Trạng thái)
    @PostMapping("/bien-the/cap-nhat")
    public String capNhatBienThe(@RequestParam("id") Integer id,
                                 @RequestParam("sanPhamId") Integer sanPhamId,
                                 @RequestParam("mauSacId") Integer mauSacId,
                                 @RequestParam("kichThuocId") Integer kichThuocId,
                                 @RequestParam("giaBan") String giaBanStr,
                                 @RequestParam(value = "giaBanBanDau", required = false) String giaBanBanDauStr,
                                 @RequestParam("soLuongTon") Integer soLuongTon,
                                 @RequestParam("trangThai") Boolean trangThai,
                                 RedirectAttributes ra) {
        try {
            BigDecimal giaBan = BigDecimal.ZERO;
            if (giaBanStr != null && !giaBanStr.trim().isEmpty()) {
                String clean = giaBanStr.replaceAll("[,.\\s]", "");
                if (!clean.isEmpty()) {
                    giaBan = new BigDecimal(clean);
                }
            }
            if (giaBan.compareTo(BigDecimal.ZERO) < 0) {
                ra.addFlashAttribute("loi", "Giá bán không được âm!");
                return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
            }
            if (soLuongTon != null && soLuongTon < 0) {
                ra.addFlashAttribute("loi", "Số lượng tồn không được âm!");
                return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
            }

            BigDecimal giaBanBanDau = giaBan;
            if (giaBanBanDauStr != null && !giaBanBanDauStr.trim().isEmpty()) {
                String clean = giaBanBanDauStr.replaceAll("[,.\\s]", "");
                if (!clean.isEmpty()) {
                    giaBanBanDau = new BigDecimal(clean);
                }
            }

            var ctOpt = sanPhamChiTietService.getById(id);
            if (ctOpt.isPresent()) {
                SanPhamChiTiet ct = ctOpt.get();
                thuocTinhService.getMauSacById(mauSacId).ifPresent(ct::setMauSac);
                thuocTinhService.getKichThuocById(kichThuocId).ifPresent(ct::setKichThuoc);
                ct.setGiaBan(giaBan);
                ct.setGiaBanBanDau(giaBanBanDau);
                
                int tonKhoCu = ct.getSoLuongTon() != null ? ct.getSoLuongTon() : 0;
                int tonKhoMoi = soLuongTon != null ? soLuongTon : 0;
                ct.setSoLuongTon(tonKhoMoi);

                // Logic 2 chiều thông minh theo tồn kho:
                // 1. Hết hàng (tồn kho = 0) -> Auto chuyển sang Ngừng bán
                // 2. Nhập có hàng lại (tồn kho > 0):
                //    - Nếu mẫu áo cha đang kinh doanh -> Auto chuyển sang Đang kinh doanh
                //    - Nếu mẫu áo cha đang ngừng kinh doanh -> Biến thể vẫn phải ngừng theo cha
                boolean statusMoi;
                if (tonKhoMoi <= 0) {
                    statusMoi = false;
                } else {
                    if (ct.getSanPham() != null && !Boolean.TRUE.equals(ct.getSanPham().getTrangThai())) {
                        statusMoi = false; // Cha ngừng bán thì con ngừng bán
                    } else {
                        // Nếu trước đó hết hàng (tonKhoCu <= 0) nay nhập hàng lại (tonKhoMoi > 0) -> Auto chuyển sang Đang bán!
                        if (tonKhoCu <= 0 || Boolean.TRUE.equals(trangThai)) {
                            statusMoi = true;
                        } else {
                            statusMoi = Boolean.TRUE.equals(trangThai);
                        }
                    }
                }
                ct.setTrangThai(statusMoi);

                // Cập nhật lại mã biến thể nếu đổi Màu hoặc Size
                if (ct.getSanPham() != null) {
                    ct.setMaSanPhamChiTiet(ct.getSanPham().getMaSanPham() + "-" + mauSacId + "-" + kichThuocId);
                }

                sanPhamChiTietService.save(ct);
                if (tonKhoMoi <= 0) {
                    ra.addFlashAttribute("thongBao", "Cập nhật biến thể thành công (Tồn kho = 0 nên tự động chuyển sang Ngừng bán)!");
                } else if (tonKhoCu <= 0 && statusMoi) {
                    ra.addFlashAttribute("thongBao", "Cập nhật biến thể thành công (Đã có hàng tồn kho nên tự động chuyển sang Đang bán)!");
                } else {
                    ra.addFlashAttribute("thongBao", "Cập nhật biến thể thành công!");
                }
            }
        } catch (Exception e) {
            String msg = e.getMessage();
            if (msg != null && (msg.contains("duplicate") || msg.contains("UNIQUE") || msg.contains("ma_san_pham_chi_tiet"))) {
                ra.addFlashAttribute("loi", "Biến thể với Màu sắc và Size này đã tồn tại trong mẫu áo!");
            } else {
                ra.addFlashAttribute("loi", "Lỗi cập nhật biến thể: " + e.getMessage());
            }
        }
        return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
    }

    // 8. Xóa Biến Thể Chi Tiết
    @PostMapping("/bien-the/xoa/{id}")
    public String xoaBienThe(@PathVariable("id") Integer id,
                             @RequestParam("sanPhamId") Integer sanPhamId,
                             RedirectAttributes ra) {
        try {
            sanPhamChiTietService.delete(id);
            ra.addFlashAttribute("thongBao", "Xóa biến thể thành công!");
        } catch (Exception e) {
            ra.addFlashAttribute("loi", "Không thể xóa biến thể này vì đã có dữ liệu hóa đơn!");
        }
        return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
    }

    // 9. Thêm link ảnh cho mẫu áo
    @PostMapping("/anh/them")
    public String themAnh(@RequestParam("sanPhamId") Integer sanPhamId,
                          @RequestParam("anhUrl") String anhUrl,
                          RedirectAttributes ra) {
        try {
            if (anhUrl == null || anhUrl.trim().isEmpty()) {
                ra.addFlashAttribute("loi", "URL ảnh không được để trống!");
                return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
            }
            String cleanUrl = anhUrl.trim();
            if (!(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://") || cleanUrl.startsWith("/"))) {
                ra.addFlashAttribute("loi", "URL ảnh không hợp lệ (chỉ chấp nhận http://, https:// hoặc đường dẫn nội bộ)!");
                return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
            }
            var spOpt = sanPhamService.getById(sanPhamId);
            if (spOpt.isPresent()) {
                Anh anh = Anh.builder()
                        .sanPham(spOpt.get())
                        .anhUrl(cleanUrl)
                        .trangThai(true)
                        .build();
                sanPhamChiTietService.saveAnh(anh);
                ra.addFlashAttribute("thongBao", "Thêm ảnh sản phẩm thành công!");
            }
        } catch (Exception e) {
            ra.addFlashAttribute("loi", "Lỗi thêm ảnh: " + e.getMessage());
        }
        return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
    }

    // 9.1 Upload nhiều file ảnh từ máy cho mẫu áo
    @PostMapping("/anh/them-nhieu")
    @Transactional(rollbackFor = Exception.class)
    public String themNhieuAnhUpload(@RequestParam("sanPhamId") Integer sanPhamId,
                                     @RequestParam("anhFiles") List<MultipartFile> anhFiles,
                                     RedirectAttributes ra) {
        List<String> uploadedUrls = new ArrayList<>();
        try {
            var spOpt = sanPhamService.getById(sanPhamId);
            if (spOpt.isEmpty()) {
                ra.addFlashAttribute("loi", "Không tìm thấy mẫu áo!");
                return "redirect:/admin/san-pham";
            }
            uploadedUrls = fileStorageService.storeImages(anhFiles, "san-pham", 8);
            if (uploadedUrls.isEmpty()) {
                ra.addFlashAttribute("loi", "Vui lòng chọn ít nhất 1 file ảnh để tải lên!");
                return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
            }
            for (String url : uploadedUrls) {
                sanPhamChiTietService.saveAnh(Anh.builder()
                        .sanPham(spOpt.get())
                        .anhUrl(url)
                        .trangThai(true)
                        .build());
            }
            ra.addFlashAttribute("thongBao", "Đã tải lên thành công " + uploadedUrls.size() + " ảnh!");
        } catch (Exception e) {
            fileStorageService.deleteAllLocalUploads(uploadedUrls);
            org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            ra.addFlashAttribute("loi", "Lỗi tải ảnh: " + e.getMessage());
        }
        return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
    }

    // 10. Xóa ảnh (nếu là file upload nội bộ thì xóa cả file vật lý)
    @PostMapping("/anh/xoa/{id}")
    public String xoaAnh(@PathVariable("id") Integer id,
                         @RequestParam("sanPhamId") Integer sanPhamId,
                         RedirectAttributes ra) {
        var anhOpt = sanPhamChiTietService.getAnhById(id);
        String oldUrl = anhOpt.map(Anh::getAnhUrl).orElse(null);
        sanPhamChiTietService.deleteAnh(id);
        fileStorageService.deleteIfLocalUpload(oldUrl);
        ra.addFlashAttribute("thongBao", "Xóa ảnh thành công!");
        return "redirect:/admin/san-pham/bien-the/" + sanPhamId;
    }
}

-- ============================================================================
-- MIGRATION V2: CHUC NANG TRA HANG & HOAN TIEN CHUAN SHOPEE (10 TRANG THAI)
-- Luu y: Khong co lenh USE co dinh de chay duoc tren ca DB that va DB test (-d).
-- ============================================================================

-- 1. Bang phieu_tra_hang
IF OBJECT_ID('dbo.phieu_tra_hang', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.phieu_tra_hang (
        [id] INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        [ma_phieu] VARCHAR(40) NOT NULL UNIQUE,
        [id_hoa_don] INT NOT NULL,
        [id_khach_hang] INT NOT NULL,
        [id_nhan_vien_duyet] INT NULL,
        [trang_thai] VARCHAR(40) NOT NULL,
        [ly_do_chinh] VARCHAR(50) NOT NULL,
        [mo_ta] NVARCHAR(1000) NULL,
        [hoan_tien_khong_tra_hang] BIT NOT NULL CONSTRAINT [DF_pth_htkth] DEFAULT 0,
        [phuong_thuc_hoan_tien] VARCHAR(40) NOT NULL,
        [thong_tin_nhan_tien] NVARCHAR(300) NULL,
        [don_vi_van_chuyen] NVARCHAR(120) NULL,
        [ma_van_don] VARCHAR(80) NULL,
        [ly_do_tu_choi] NVARCHAR(500) NULL,
        [tong_tien_hoan_du_kien] DECIMAL(18,0) NOT NULL CONSTRAINT [DF_pth_tthdk] DEFAULT 0,
        [ngay_tao] DATETIME2 NOT NULL CONSTRAINT [DF_pth_ngay_tao] DEFAULT GETDATE(),
        [ngay_cap_nhat] DATETIME2 NOT NULL CONSTRAINT [DF_pth_ngay_cap_nhat] DEFAULT GETDATE(),
        CONSTRAINT [FK_pth_hd] FOREIGN KEY ([id_hoa_don]) REFERENCES dbo.hoa_don([id]),
        CONSTRAINT [FK_pth_kh] FOREIGN KEY ([id_khach_hang]) REFERENCES dbo.khach_hang([id]),
        CONSTRAINT [FK_pth_nv] FOREIGN KEY ([id_nhan_vien_duyet]) REFERENCES dbo.nhan_vien([id])
    );
END
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_pth_kh_tt' AND object_id = OBJECT_ID('dbo.phieu_tra_hang'))
    CREATE INDEX [IX_pth_kh_tt] ON dbo.phieu_tra_hang ([id_khach_hang], [trang_thai]);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_pth_hd' AND object_id = OBJECT_ID('dbo.phieu_tra_hang'))
    CREATE INDEX [IX_pth_hd] ON dbo.phieu_tra_hang ([id_hoa_don]);
GO

-- 2. Bang chi_tiet_tra_hang
IF OBJECT_ID('dbo.chi_tiet_tra_hang', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.chi_tiet_tra_hang (
        [id] INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        [id_phieu_tra_hang] INT NOT NULL,
        [id_hoa_don_chi_tiet] INT NOT NULL,
        [id_san_pham_chi_tiet] INT NOT NULL,
        [so_luong_tra] INT NOT NULL,
        [don_gia_hoan] DECIMAL(18,0) NOT NULL,
        [thanh_tien_hoan] DECIMAL(18,0) NOT NULL,
        [tinh_trang_kiem_tra] VARCHAR(40) NOT NULL CONSTRAINT [DF_ctth_ttkt] DEFAULT 'CHUA_KIEM_TRA',
        [du_dieu_kien_hoan_tien] BIT NOT NULL CONSTRAINT [DF_ctth_ddkht] DEFAULT 0,
        [nhap_lai_kho] BIT NOT NULL CONSTRAINT [DF_ctth_nlk] DEFAULT 0,
        [ghi_chu_kiem_tra] NVARCHAR(500) NULL,
        CONSTRAINT [FK_ctth_pth] FOREIGN KEY ([id_phieu_tra_hang]) REFERENCES dbo.phieu_tra_hang([id]) ON DELETE CASCADE,
        CONSTRAINT [FK_ctth_hdct] FOREIGN KEY ([id_hoa_don_chi_tiet]) REFERENCES dbo.hoa_don_chi_tiet([id]),
        CONSTRAINT [FK_ctth_spct] FOREIGN KEY ([id_san_pham_chi_tiet]) REFERENCES dbo.san_pham_chi_tiet([id]),
        CONSTRAINT [CK_ctth_sl] CHECK ([so_luong_tra] > 0)
    );
END
GO

-- 3. Bang bang_chung_tra_hang
IF OBJECT_ID('dbo.bang_chung_tra_hang', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.bang_chung_tra_hang (
        [id] INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        [id_phieu_tra_hang] INT NOT NULL,
        [loai_file] VARCHAR(20) NOT NULL,
        [duong_dan_url] NVARCHAR(500) NOT NULL,
        [ngay_tao] DATETIME2 NOT NULL CONSTRAINT [DF_bcth_ngay_tao] DEFAULT GETDATE(),
        CONSTRAINT [FK_bcth_pth] FOREIGN KEY ([id_phieu_tra_hang]) REFERENCES dbo.phieu_tra_hang([id]) ON DELETE CASCADE
    );
END
GO

-- 4. Bang lich_su_tra_hang
IF OBJECT_ID('dbo.lich_su_tra_hang', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.lich_su_tra_hang (
        [id] INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        [id_phieu_tra_hang] INT NOT NULL,
        [trang_thai_tu] VARCHAR(40) NULL,
        [trang_thai_den] VARCHAR(40) NOT NULL,
        [hanh_dong] NVARCHAR(150) NOT NULL,
        [ghi_chu] NVARCHAR(1000) NULL,
        [nguoi_thuc_hien] NVARCHAR(150) NOT NULL,
        [id_nhan_vien] INT NULL,
        [id_khach_hang] INT NULL,
        [ngay_thuc_hien] DATETIME2 NOT NULL CONSTRAINT [DF_lsth_ngay] DEFAULT GETDATE(),
        CONSTRAINT [FK_lsth_pth] FOREIGN KEY ([id_phieu_tra_hang]) REFERENCES dbo.phieu_tra_hang([id]) ON DELETE CASCADE,
        CONSTRAINT [FK_lsth_nv] FOREIGN KEY ([id_nhan_vien]) REFERENCES dbo.nhan_vien([id]),
        CONSTRAINT [FK_lsth_kh] FOREIGN KEY ([id_khach_hang]) REFERENCES dbo.khach_hang([id])
    );
END
GO

-- 5. Bang hoan_tien
IF OBJECT_ID('dbo.hoan_tien', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.hoan_tien (
        [id] INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        [ma_hoan_tien] VARCHAR(40) NOT NULL UNIQUE,
        [id_phieu_tra_hang] INT NOT NULL UNIQUE,
        [so_tien] DECIMAL(18,0) NOT NULL,
        [phuong_thuc] VARCHAR(40) NOT NULL,
        [thong_tin_tai_khoan] NVARCHAR(300) NULL,
        [ma_giao_dich] VARCHAR(100) NULL,
        [trang_thai] VARCHAR(40) NOT NULL,
        [id_nhan_vien] INT NULL,
        [ngay_tao] DATETIME2 NOT NULL CONSTRAINT [DF_ht_ngay_tao] DEFAULT GETDATE(),
        [ngay_hoan_tien] DATETIME2 NULL,
        [ghi_chu] NVARCHAR(500) NULL,
        CONSTRAINT [FK_ht_pth] FOREIGN KEY ([id_phieu_tra_hang]) REFERENCES dbo.phieu_tra_hang([id]) ON DELETE CASCADE,
        CONSTRAINT [FK_ht_nv] FOREIGN KEY ([id_nhan_vien]) REFERENCES dbo.nhan_vien([id])
    );
END
GO

-- 6. Bang phieu_nhap_hang_hoan
IF OBJECT_ID('dbo.phieu_nhap_hang_hoan', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.phieu_nhap_hang_hoan (
        [id] INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        [ma_phieu_nhap] VARCHAR(40) NOT NULL UNIQUE,
        [id_phieu_tra_hang] INT NOT NULL,
        [id_nhan_vien] INT NULL,
        [tong_so_luong_nhap_kho] INT NOT NULL CONSTRAINT [DF_pnhh_nhap] DEFAULT 0,
        [tong_so_luong_hong] INT NOT NULL CONSTRAINT [DF_pnhh_hong] DEFAULT 0,
        [ghi_chu] NVARCHAR(500) NULL,
        [ngay_nhap] DATETIME2 NOT NULL CONSTRAINT [DF_pnhh_ngay] DEFAULT GETDATE(),
        CONSTRAINT [FK_pnhh_pth] FOREIGN KEY ([id_phieu_tra_hang]) REFERENCES dbo.phieu_tra_hang([id]) ON DELETE CASCADE,
        CONSTRAINT [FK_pnhh_nv] FOREIGN KEY ([id_nhan_vien]) REFERENCES dbo.nhan_vien([id])
    );
END
GO

-- 7. Bo sung ho tro Doi hang (Doi size / Doi mau -> Tao don hang moi)
IF COL_LENGTH('dbo.phieu_tra_hang', 'loai_yeu_cau') IS NULL
BEGIN
    ALTER TABLE dbo.phieu_tra_hang ADD [loai_yeu_cau] VARCHAR(30) NOT NULL CONSTRAINT [DF_pth_loai_yc] DEFAULT 'TRA_HANG_HOAN_TIEN';
END
GO

IF COL_LENGTH('dbo.phieu_tra_hang', 'id_hoa_don_doi_moi') IS NULL
BEGIN
    ALTER TABLE dbo.phieu_tra_hang ADD [id_hoa_don_doi_moi] INT NULL;
    ALTER TABLE dbo.phieu_tra_hang ADD CONSTRAINT [FK_pth_hd_doi] FOREIGN KEY ([id_hoa_don_doi_moi]) REFERENCES dbo.hoa_don([id]);
END
GO

IF COL_LENGTH('dbo.chi_tiet_tra_hang', 'id_san_pham_chi_tiet_doi') IS NULL
BEGIN
    ALTER TABLE dbo.chi_tiet_tra_hang ADD [id_san_pham_chi_tiet_doi] INT NULL;
    ALTER TABLE dbo.chi_tiet_tra_hang ADD CONSTRAINT [FK_ctth_spct_doi] FOREIGN KEY ([id_san_pham_chi_tiet_doi]) REFERENCES dbo.san_pham_chi_tiet([id]);
END
GO

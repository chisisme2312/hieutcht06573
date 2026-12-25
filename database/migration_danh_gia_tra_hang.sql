-- Migration cho Phan B (Da nhan hang + Danh gia) & Phan C (Yeu cau tra hang / hoan tien)
-- Script idempotent: chay lai nhieu lan khong loi tren SQL Server [luon_vui_tuoi_shop]

USE [luon_vui_tuoi_shop];
GO

-- 1. Bo sung cot ngay_hoan_thanh vao bang hoa_don (Phan B)
IF COL_LENGTH('dbo.hoa_don', 'ngay_hoan_thanh') IS NULL
BEGIN
    ALTER TABLE dbo.hoa_don ADD [ngay_hoan_thanh] DATETIME2 NULL;
END
GO

-- 2. Bang danh_gia (Phan B)
IF OBJECT_ID('dbo.danh_gia', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.danh_gia (
        [id] INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        [id_hoa_don_chi_tiet] INT NOT NULL,
        [id_san_pham] INT NOT NULL,
        [id_khach_hang] INT NOT NULL,
        [so_sao] INT NOT NULL,
        [noi_dung] NVARCHAR(1000) NULL,
        [trang_thai] BIT NOT NULL CONSTRAINT [DF_danh_gia_trang_thai] DEFAULT 1,
        [ngay_tao] DATETIME2 NOT NULL CONSTRAINT [DF_danh_gia_ngay_tao] DEFAULT GETDATE(),
        CONSTRAINT [UQ_danh_gia_hdct] UNIQUE ([id_hoa_don_chi_tiet]),
        CONSTRAINT [CK_danh_gia_so_sao] CHECK ([so_sao] BETWEEN 1 AND 5),
        CONSTRAINT [FK_danh_gia_hdct] FOREIGN KEY ([id_hoa_don_chi_tiet]) REFERENCES dbo.hoa_don_chi_tiet([id]),
        CONSTRAINT [FK_danh_gia_sp] FOREIGN KEY ([id_san_pham]) REFERENCES dbo.san_pham([id]),
        CONSTRAINT [FK_danh_gia_kh] FOREIGN KEY ([id_khach_hang]) REFERENCES dbo.khach_hang([id])
    );
END
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_danh_gia_sp_tt' AND object_id = OBJECT_ID('dbo.danh_gia'))
    CREATE INDEX [IX_danh_gia_sp_tt] ON dbo.danh_gia ([id_san_pham], [trang_thai], [ngay_tao] DESC);
GO

-- 3. Bang danh_gia_anh (Phan B)
IF OBJECT_ID('dbo.danh_gia_anh', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.danh_gia_anh (
        [id] INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        [id_danh_gia] INT NOT NULL,
        [anh_url] NVARCHAR(500) NOT NULL,
        CONSTRAINT [FK_danh_gia_anh_dg] FOREIGN KEY ([id_danh_gia]) REFERENCES dbo.danh_gia([id]) ON DELETE CASCADE
    );
END
GO

-- 4. Bang yeu_cau_tra_hang (Phan C)
IF OBJECT_ID('dbo.yeu_cau_tra_hang', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.yeu_cau_tra_hang (
        [id] INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        [ma_yeu_cau] NVARCHAR(40) NOT NULL,
        [id_hoa_don] INT NOT NULL,
        [id_khach_hang] INT NOT NULL,
        [ly_do] NVARCHAR(50) NOT NULL,
        [mo_ta] NVARCHAR(1000) NULL,
        [trang_thai] NVARCHAR(50) NOT NULL,
        [trang_thai_don_truoc] NVARCHAR(100) NOT NULL,
        [huong_xu_ly] NVARCHAR(60) NULL,
        [so_tien_hoan] DECIMAL(18,0) NULL,
        [da_nhap_kho] BIT NOT NULL CONSTRAINT [DF_ycth_da_nhap_kho] DEFAULT 0,
        [ghi_chu_admin] NVARCHAR(500) NULL,
        [ngay_tao] DATETIME2 NOT NULL CONSTRAINT [DF_ycth_ngay_tao] DEFAULT GETDATE(),
        [ngay_xu_ly] DATETIME2 NULL,
        CONSTRAINT [UQ_ycth_ma_yeu_cau] UNIQUE ([ma_yeu_cau]),
        CONSTRAINT [FK_ycth_hoa_don] FOREIGN KEY ([id_hoa_don]) REFERENCES dbo.hoa_don([id]),
        CONSTRAINT [FK_ycth_khach_hang] FOREIGN KEY ([id_khach_hang]) REFERENCES dbo.khach_hang([id])
    );
END
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_ycth_hd_tt' AND object_id = OBJECT_ID('dbo.yeu_cau_tra_hang'))
    CREATE INDEX [IX_ycth_hd_tt] ON dbo.yeu_cau_tra_hang ([id_hoa_don], [trang_thai]);
GO

-- 5. Bang yeu_cau_tra_hang_anh (Phan C)
IF OBJECT_ID('dbo.yeu_cau_tra_hang_anh', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.yeu_cau_tra_hang_anh (
        [id] INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        [id_yeu_cau] INT NOT NULL,
        [anh_url] NVARCHAR(500) NOT NULL,
        CONSTRAINT [FK_ycth_anh_yc] FOREIGN KEY ([id_yeu_cau]) REFERENCES dbo.yeu_cau_tra_hang([id]) ON DELETE CASCADE
    );
END
GO

-- 6. Bo sung hoa_don.da_thanh_toan de phan biet don da chuyen tien hay chua
IF COL_LENGTH('dbo.hoa_don', 'da_thanh_toan') IS NULL
BEGIN
    ALTER TABLE dbo.hoa_don ADD [da_thanh_toan] BIT NOT NULL CONSTRAINT [DF_hoa_don_da_thanh_toan] DEFAULT 0;
END
GO

-- Cac don da hoan thanh truoc day mac dinh xem nhu da thanh toan
UPDATE dbo.hoa_don SET [da_thanh_toan] = 1 WHERE [trang_thai] = N'Đã hoàn thành' AND [da_thanh_toan] = 0;
-- Don da huy nhung chua thanh toan thi khong cho hoan tien
UPDATE dbo.hoa_don SET [can_hoan_tien] = 0 WHERE [trang_thai] = N'Đã hủy' AND [da_thanh_toan] = 0 AND [can_hoan_tien] = 1;
GO

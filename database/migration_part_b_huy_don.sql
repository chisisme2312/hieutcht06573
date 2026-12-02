-- Migration cho Phan B: Bo sung cac cot theo doi huy don vao bang [hoa_don]
-- Chay script nay tren database that [luon_vui_tuoi_shop] truoc khi su dung tinh nang huy don

USE [luon_vui_tuoi_shop];
GO

IF COL_LENGTH('dbo.hoa_don', 'ly_do_huy') IS NULL
    ALTER TABLE dbo.hoa_don ADD [ly_do_huy] NVARCHAR(500) NULL;
GO

IF COL_LENGTH('dbo.hoa_don', 'ngay_huy') IS NULL
    ALTER TABLE dbo.hoa_don ADD [ngay_huy] DATETIME2 NULL;
GO

IF COL_LENGTH('dbo.hoa_don', 'nguoi_huy') IS NULL
    ALTER TABLE dbo.hoa_don ADD [nguoi_huy] NVARCHAR(150) NULL;
GO

IF COL_LENGTH('dbo.hoa_don', 'can_hoan_tien') IS NULL
    ALTER TABLE dbo.hoa_don ADD [can_hoan_tien] BIT NULL DEFAULT 0;
GO

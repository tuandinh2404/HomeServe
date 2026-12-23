-- =====================================================================
-- HomeServe — nang-cap-2412.sql
-- Nâng cấp CSDL ĐANG CHẠY (Supabase) lên bản có: thợ đa năng, bằng cấp thợ,
-- báo giá chi tiết (loại dòng, đơn vị, ghi chú), ảnh dịch vụ.
--
-- CHỈ THÊM, KHÔNG XÓA dữ liệu. Chạy lại nhiều lần cũng được (đã có thì bỏ qua).
-- Thứ tự: chạy file này TRƯỚC, rồi mới deploy backend mới. Backend cũ vẫn chạy được với CSDL đã nâng cấp.
-- Cách chạy: Supabase → SQL Editor → dán toàn bộ file → Run.
-- Cài CSDL mới từ đầu: schema.sql → seed.sql → seed-tai-khoan.sql → file này
-- (schema.sql đã có bảng/cột mới; file này chép nghề của thợ mẫu sang tho_nghe và thêm dữ liệu demo).
-- =====================================================================

BEGIN;

-- 1. Thợ đa năng ------------------------------------------------------
CREATE TABLE IF NOT EXISTS tho_nghe (
  ho_so_tho_id INTEGER NOT NULL REFERENCES ho_so_tho (id) ON DELETE CASCADE,
  danh_muc_id  INTEGER NOT NULL REFERENCES danh_muc_dv (id),
  PRIMARY KEY (ho_so_tho_id, danh_muc_id)
);
CREATE INDEX IF NOT EXISTS idx_tho_nghe_danh_muc ON tho_nghe (danh_muc_id);
ALTER TABLE tho_nghe ENABLE ROW LEVEL SECURITY;

-- Nghề cũ (1 nghề / thợ) chép sang bảng mới, để thợ đang có vẫn được tìm thấy.
INSERT INTO tho_nghe (ho_so_tho_id, danh_muc_id)
SELECT id, nghe_id FROM ho_so_tho
ON CONFLICT DO NOTHING;

-- 2. Hồ sơ chi tiết -----------------------------------------------------
ALTER TABLE ho_so_tho ADD COLUMN IF NOT EXISTS gioi_thieu TEXT;

CREATE TABLE IF NOT EXISTS bang_cap_tho (
  id           SERIAL PRIMARY KEY,
  ho_so_tho_id INTEGER      NOT NULL REFERENCES ho_so_tho (id) ON DELETE CASCADE,
  loai         VARCHAR(10)  NOT NULL CHECK (loai IN ('BANG_CAP', 'CHUNG_CHI', 'GIAY_PHEP')),
  ten          VARCHAR(150) NOT NULL,
  noi_cap      VARCHAR(150),
  nam_cap      SMALLINT     CHECK (nam_cap BETWEEN 1950 AND 2100),
  anh_url      TEXT
);
CREATE INDEX IF NOT EXISTS idx_bang_cap_tho_ho_so ON bang_cap_tho (ho_so_tho_id);
ALTER TABLE bang_cap_tho ENABLE ROW LEVEL SECURITY;

-- Ảnh chứng chỉ cũ (1 link / thợ) chép thành 1 dòng chứng chỉ.
INSERT INTO bang_cap_tho (ho_so_tho_id, loai, ten, anh_url)
SELECT hs.id, 'CHUNG_CHI', 'Chứng chỉ nghề', hs.chung_chi_url
FROM ho_so_tho hs
WHERE hs.chung_chi_url IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM bang_cap_tho bc WHERE bc.ho_so_tho_id = hs.id AND bc.anh_url = hs.chung_chi_url);

-- 3. Báo giá chi tiết ---------------------------------------------------
ALTER TABLE bao_gia_chi_tiet
  ADD COLUMN IF NOT EXISTS loai VARCHAR(10) NOT NULL DEFAULT 'CONG_THO'
    CHECK (loai IN ('VAT_TU', 'CONG_THO', 'PHI_KHAC')),
  ADD COLUMN IF NOT EXISTS don_vi VARCHAR(20),
  ADD COLUMN IF NOT EXISTS ghi_chu VARCHAR(300);

-- Dòng mẫu "Vật tư thay thế" (seed-tai-khoan.sql) vốn là vật tư.
UPDATE bao_gia_chi_tiet SET loai = 'VAT_TU'
WHERE hang_muc = 'Vật tư thay thế' AND loai = 'CONG_THO';

-- 4. Ảnh dịch vụ --------------------------------------------------------
ALTER TABLE dich_vu ADD COLUMN IF NOT EXISTS anh_url TEXT;

-- 5. Dữ liệu demo cho tài khoản mẫu tho.dien@ ----------------------------
-- Thêm nghề Máy lạnh (thợ đa năng) và 2 bằng cấp. Tài khoản không có thì bỏ qua.
INSERT INTO tho_nghe (ho_so_tho_id, danh_muc_id)
SELECT hs.id, dm.id
FROM ho_so_tho hs
JOIN nguoi_dung nd ON nd.id = hs.nguoi_dung_id AND nd.email = 'tho.dien@homeserve.vn'
JOIN danh_muc_dv dm ON dm.ten = 'Máy lạnh'
ON CONFLICT DO NOTHING;

UPDATE ho_so_tho hs
SET gioi_thieu = 'Thợ điện dân dụng, nhận thêm vệ sinh và sửa máy lạnh. Làm gọn, dọn sạch trước khi về.'
FROM nguoi_dung nd
WHERE nd.id = hs.nguoi_dung_id AND nd.email = 'tho.dien@homeserve.vn' AND hs.gioi_thieu IS NULL;

INSERT INTO bang_cap_tho (ho_so_tho_id, loai, ten, noi_cap, nam_cap)
SELECT hs.id, v.loai, v.ten, v.noi_cap, v.nam_cap
FROM ho_so_tho hs
JOIN nguoi_dung nd ON nd.id = hs.nguoi_dung_id AND nd.email = 'tho.dien@homeserve.vn'
CROSS JOIN (VALUES
  ('BANG_CAP',  'Trung cấp Điện công nghiệp', 'Trường trung cấp nghề', 2017),
  ('CHUNG_CHI', 'Chứng chỉ an toàn điện',      'Trung tâm dạy nghề',    2021)
) AS v (loai, ten, noi_cap, nam_cap)
WHERE NOT EXISTS (SELECT 1 FROM bang_cap_tho bc WHERE bc.ho_so_tho_id = hs.id AND bc.ten = v.ten);

COMMIT;

-- =====================================================================
-- HomeServe — seed-tai-khoan.sql
-- Tài khoản thử, mỗi vai trò ít nhất 1 (đề yêu cầu ghi trong README).
-- Chạy SAU schema.sql và seed.sql. Chạy lại nhiều lần cũng được (trùng thì bỏ qua),
-- KHÔNG xóa dữ liệu khác.
--
-- Mật khẩu mọi tài khoản: 123456
-- (mat_khau_hash bên dưới là bcrypt của "123456", tạo bằng bcryptjs, 10 vòng)
-- =====================================================================

INSERT INTO nguoi_dung (email, mat_khau_hash, ho_ten, sdt, vai_tro) VALUES
  ('quantri@homeserve.vn',      '$2b$10$HiV4Yg86n.Jfx8e68TNr0O.gO9FfefgvtdXA.TQ8r20lVvBbCMsjG', 'Quản trị HomeServe', '0900000001', 'QUAN_TRI'),
  ('tho.dien@homeserve.vn',     '$2b$10$HiV4Yg86n.Jfx8e68TNr0O.gO9FfefgvtdXA.TQ8r20lVvBbCMsjG', 'Trần Văn Điện',      '0900000002', 'THO'),
  ('tho.choduyet@homeserve.vn', '$2b$10$HiV4Yg86n.Jfx8e68TNr0O.gO9FfefgvtdXA.TQ8r20lVvBbCMsjG', 'Lê Văn Nước',        '0900000003', 'THO'),
  ('khach@homeserve.vn',        '$2b$10$HiV4Yg86n.Jfx8e68TNr0O.gO9FfefgvtdXA.TQ8r20lVvBbCMsjG', 'Nguyễn Thị Khách',   '0900000004', 'KHACH')
ON CONFLICT (email) DO NOTHING;

-- Hồ sơ cho 2 thợ: 1 đã duyệt (nhận việc được), 1 đang chờ duyệt (để thử màn duyệt hồ sơ)
INSERT INTO ho_so_tho (nguoi_dung_id, nghe_id, kinh_nghiem_nam, khu_vuc_id, trang_thai_duyet, diem_tb, so_viec)
SELECT nd.id, dm.id, v.kinh_nghiem, kv.id, v.trang_thai, v.diem_tb, v.so_viec
FROM (VALUES
  ('tho.dien@homeserve.vn',     'Điện', 5, 'Quận 1', 'DA_DUYET',  4.8, 32),
  ('tho.choduyet@homeserve.vn', 'Nước', 2, 'Quận 3', 'CHO_DUYET', 0.0, 0)
) AS v (email, nghe, kinh_nghiem, khu_vuc, trang_thai, diem_tb, so_viec)
JOIN nguoi_dung nd  ON nd.email = v.email
JOIN danh_muc_dv dm ON dm.ten = v.nghe
JOIN khu_vuc kv     ON kv.ten = v.khu_vuc
ON CONFLICT (nguoi_dung_id) DO NOTHING;

-- Nghề chính của 2 thợ trên vào bảng tho_nghe (tìm thợ phù hợp đọc bảng này)
INSERT INTO tho_nghe (ho_so_tho_id, danh_muc_id)
SELECT id, nghe_id FROM ho_so_tho
ON CONFLICT DO NOTHING;

-- Đơn demo cho khach@ và tho.dien@ (cùng nghề Điện, khu vực Quận 1), mỗi đơn ở một bước của luồng,
-- để đăng nhập 2 tài khoản này là thấy dữ liệu ngay:
--   1 CHO_NHAN (quản trị giao được cho tho.dien) · 2 đã giao, chờ thợ nhận · 3 đã nhận, chờ bắt đầu
--   4 DANG_LAM có báo giá (1 dòng vượt trần, khách thanh toán được) · 5 HOAN_TAT đã thanh toán, chưa đánh giá
-- Khách đã có đơn thì bỏ qua cả khối, nên chạy lại file nhiều lần không bị nhân đôi.
DO $$
DECLARE
  khach integer := (SELECT id FROM nguoi_dung WHERE email = 'khach@homeserve.vn');
  tho   integer := (SELECT id FROM nguoi_dung WHERE email = 'tho.dien@homeserve.vn');
  q1    integer := (SELECT id FROM khu_vuc WHERE ten = 'Quận 1');
  ti_le numeric := (SELECT gia_tri::numeric FROM cau_hinh WHERE khoa = 'ti_le_hoa_hong');
  d     record;
  don   integer;
BEGIN
  IF EXISTS (SELECT 1 FROM yeu_cau WHERE khach_id = khach) THEN
    RETURN;
  END IF;

  FOR d IN
    SELECT v.*, dv.id AS dich_vu_id, dv.gia_san, dv.gia_tran
    FROM (VALUES
      (1, 'Thay ổ cắm',        'CHO_NHAN', NULL,           'Ổ cắm phòng khách bị cháy đen',     '12 Lê Lợi, Quận 1',       2),
      (2, 'Lắp quạt trần',     'CHO_NHAN', 'CHO_THO_NHAN', 'Lắp quạt trần phòng ngủ',           '45 Pasteur, Quận 1',      5),
      (3, 'Thay aptomat (CB)', 'DA_NHAN',  'DA_NHAN',      'CB nhảy liên tục khi bật máy lạnh', '8 Nguyễn Huệ, Quận 1',    26),
      (4, 'Sửa chập điện',     'DANG_LAM', 'DA_NHAN',      'Chập điện ở nhà bếp',               '101 Hai Bà Trưng, Quận 1', 30),
      (5, 'Lắp đèn trần',      'HOAN_TAT', 'DA_NHAN',      'Lắp 4 đèn led âm trần',             '7 Đồng Khởi, Quận 1',     72)
    ) AS v (thu_tu, dich_vu, trang_thai, trang_thai_pc, mo_ta, dia_chi, so_gio_truoc)
    JOIN dich_vu dv ON dv.ten = v.dich_vu
    ORDER BY v.thu_tu
  LOOP
    INSERT INTO yeu_cau (khach_id, dich_vu_id, khu_vuc_id, mo_ta, dia_chi,
                         thoi_gian_mong_muon, trang_thai, tao_luc)
    VALUES (khach, d.dich_vu_id, q1, d.mo_ta, d.dia_chi,
            now() + interval '1 day', d.trang_thai, now() - d.so_gio_truoc * interval '1 hour')
    RETURNING id INTO don;

    IF d.trang_thai_pc IS NOT NULL THEN
      INSERT INTO phan_cong (yeu_cau_id, tho_id, trang_thai, thoi_gian_du_kien_toi, phan_cong_luc, nhan_luc)
      VALUES (don, tho, d.trang_thai_pc,
              CASE WHEN d.trang_thai_pc = 'DA_NHAN' THEN now() + interval '1 day' END,
              now() - d.so_gio_truoc * interval '1 hour' + interval '40 minutes',
              CASE WHEN d.trang_thai_pc = 'DA_NHAN'
                   THEN now() - d.so_gio_truoc * interval '1 hour' + interval '65 minutes' END);
    END IF;

    -- Đơn đang làm / hoàn tất có báo giá: công thợ + 1 hạng mục vật tư (đơn đang làm: vượt trần, chờ quản trị xem)
    IF d.trang_thai IN ('DANG_LAM', 'HOAN_TAT') THEN
      INSERT INTO bao_gia_chi_tiet (yeu_cau_id, tho_id, dich_vu_id, hang_muc, so_luong, don_gia, vuot_tran)
      VALUES
        (don, tho, d.dich_vu_id, 'Công ' || lower(d.dich_vu), 1, d.gia_san, false),
        (don, tho, d.dich_vu_id, 'Vật tư thay thế', 1,
         CASE WHEN d.trang_thai = 'DANG_LAM' THEN d.gia_tran + 100000 ELSE d.gia_san END,
         d.trang_thai = 'DANG_LAM');
    END IF;

    IF d.trang_thai = 'HOAN_TAT' THEN
      INSERT INTO thanh_toan (yeu_cau_id, tong_tien, ti_le_hoa_hong, hoa_hong_san, hinh_thuc, thoi_diem)
      SELECT don, t.tong, ti_le, round(t.tong * ti_le)::integer, 'TIEN_MAT', now() - interval '2 days'
      FROM (SELECT sum(thanh_tien)::integer AS tong FROM bao_gia_chi_tiet WHERE yeu_cau_id = don) t;
    END IF;
  END LOOP;
END $$;

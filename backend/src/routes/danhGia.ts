import { Router } from "express";

import { giaoDich } from "../db.js";
import { loi } from "../loi.js";
import { canDangNhap, chiCho } from "../middleware/xacThuc.js";

export const danhGiaRouter = Router();

// Khách đánh giá thợ, hoặc thợ đánh giá khách, sau khi yêu cầu đã HOAN_TAT.
// Người được đánh giá do server tự suy ra từ yêu cầu, app không gửi lên (tránh đánh giá nhầm người).
danhGiaRouter.post(
  "/danh-gia",
  canDangNhap,
  chiCho("KHACH", "THO"),
  async (req, res) => {
    const { yeu_cau_id, so_sao, noi_dung } = req.body ?? {};
    const toi = req.nguoiDung!;

    if (!Number.isInteger(yeu_cau_id) || yeu_cau_id <= 0 || yeu_cau_id > 2147483647) {
      throw loi.saiDuLieu("Mã yêu cầu phải là số nguyên dương", "yeu_cau_id");
    }
    if (!Number.isInteger(so_sao) || so_sao < 1 || so_sao > 5) {
      throw loi.saiDuLieu("Số sao phải là số nguyên từ 1 đến 5", "so_sao");
    }
    if (noi_dung !== undefined && noi_dung !== null && typeof noi_dung !== "string") {
      throw loi.saiDuLieu("Nội dung phải là chữ", "noi_dung");
    }
    const noiDung = typeof noi_dung === "string" && noi_dung.trim() !== "" ? noi_dung.trim() : null;
    if (noiDung !== null && noiDung.length > 1000) {
      throw loi.saiDuLieu("Nội dung tối đa 1000 ký tự", "noi_dung");
    }

    try {
      const danhGia = await giaoDich(async (client) => {
        // Lấy yêu cầu + thợ đã nhận. FOR UPDATE: khóa yêu cầu để 2 lần bấm cùng lúc không cùng tính điểm.
        const { rows: [don] } = await client.query(
          `SELECT yc.khach_id, yc.trang_thai, pc.tho_id
           FROM yeu_cau yc
           LEFT JOIN phan_cong pc ON pc.yeu_cau_id = yc.id AND pc.trang_thai = 'DA_NHAN'
           WHERE yc.id = $1
           FOR UPDATE OF yc`,
          [yeu_cau_id],
        );
        if (!don) throw loi.khongTimThay("Không tìm thấy yêu cầu");

        // Khách chấm thợ của đơn mình; thợ chấm khách của đơn mình nhận. Người ngoài → 403.
        let nguoiDuocDanhGiaId: number | null;
        if (toi.vaiTro === "KHACH") {
          if (don.khach_id !== toi.id) throw loi.khongDuQuyen("Đây không phải yêu cầu của bạn");
          nguoiDuocDanhGiaId = don.tho_id;
        } else {
          if (don.tho_id !== toi.id) throw loi.khongDuQuyen("Bạn không nhận yêu cầu này");
          nguoiDuocDanhGiaId = don.khach_id;
        }

        if (don.trang_thai !== "HOAN_TAT" || nguoiDuocDanhGiaId === null) {
          throw loi.xungDot("Chỉ đánh giá được yêu cầu đã hoàn tất");
        }

        const { rows: [moi] } = await client.query(
          `INSERT INTO danh_gia (yeu_cau_id, nguoi_danh_gia_id, nguoi_duoc_danh_gia_id, so_sao, noi_dung)
           VALUES ($1, $2, $3, $4, $5)
           RETURNING *`,
          [yeu_cau_id, toi.id, nguoiDuocDanhGiaId, so_sao, noiDung],
        );

        // Khách chấm thợ → tính lại điểm trung bình của thợ. Cùng transaction với lệnh INSERT,
        // nên nếu bước này lỗi thì đánh giá cũng không được lưu (không bao giờ lệch điểm).
        if (toi.vaiTro === "KHACH") {
          await client.query(
            `UPDATE ho_so_tho
             SET diem_tb = (SELECT round(avg(so_sao), 1) FROM danh_gia WHERE nguoi_duoc_danh_gia_id = $1)
             WHERE nguoi_dung_id = $1`,
            [nguoiDuocDanhGiaId],
          );
        }

        return moi;
      });

      res.status(201).json(danhGia);
    } catch (e) {
      // 23505 = trùng UNIQUE (yeu_cau_id, nguoi_danh_gia_id): mỗi người chỉ đánh giá 1 lần / yêu cầu
      if ((e as { code?: string }).code === "23505") throw loi.xungDot("Bạn đã đánh giá yêu cầu này rồi");
      throw e;
    }
  },
);

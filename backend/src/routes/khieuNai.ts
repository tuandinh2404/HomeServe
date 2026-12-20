import { Router } from "express";

import { giaoDich, pool } from "../db.js";
import { loi } from "../loi.js";
import { canDangNhap, chiCho } from "../middleware/xacThuc.js";

export const khieuNaiRouter = Router();

const LOAI = ["GIA_VUOT_TRAN", "CHAT_LUONG", "THAI_DO", "KHAC"];
const TRANG_THAI = ["MOI", "DANG_XU_LY", "DA_XU_LY"];

// Đọc chữ bắt buộc: phải là chuỗi, bỏ khoảng trắng 2 đầu, không rỗng, không quá dài.
function docChu(giaTri: unknown, truong: string, toiDa: number): string {
  if (typeof giaTri !== "string" || giaTri.trim() === "") {
    throw loi.saiDuLieu("Không được để trống", truong);
  }
  if (giaTri.trim().length > toiDa) {
    throw loi.saiDuLieu(`Tối đa ${toiDa} ký tự`, truong);
  }
  return giaTri.trim();
}

// 1. Khách gửi khiếu nại về yêu cầu của mình. Đơn phải đã có thợ nhận (khiếu nại là về thợ).
khieuNaiRouter.post(
  "/khieu-nai",
  canDangNhap,
  chiCho("KHACH"),
  async (req, res) => {
    const { yeu_cau_id, loai, noi_dung } = req.body ?? {};
    const khachId = req.nguoiDung!.id;

    if (!Number.isInteger(yeu_cau_id) || yeu_cau_id <= 0 || yeu_cau_id > 2147483647) {
      throw loi.saiDuLieu("Mã yêu cầu phải là số nguyên dương", "yeu_cau_id");
    }
    if (!LOAI.includes(loai)) {
      throw loi.saiDuLieu(`Loại khiếu nại phải là một trong: ${LOAI.join(", ")}`, "loai");
    }
    const noiDung = docChu(noi_dung, "noi_dung", 2000);

    const { rows: [don] } = await pool.query(
      `SELECT yc.khach_id,
              EXISTS (SELECT 1 FROM phan_cong pc
                      WHERE pc.yeu_cau_id = yc.id AND pc.trang_thai = 'DA_NHAN') AS co_tho
       FROM yeu_cau yc
       WHERE yc.id = $1`,
      [yeu_cau_id],
    );
    if (!don) throw loi.khongTimThay("Không tìm thấy yêu cầu");
    if (don.khach_id !== khachId) throw loi.khongDuQuyen("Đây không phải yêu cầu của bạn");
    if (!don.co_tho) throw loi.xungDot("Yêu cầu chưa có thợ nhận nên chưa khiếu nại được");

    const { rows: [moi] } = await pool.query(
      `INSERT INTO khieu_nai (yeu_cau_id, khach_id, loai, noi_dung)
       VALUES ($1, $2, $3, $4)
       RETURNING *`,
      [yeu_cau_id, khachId, loai, noiDung],
    );

    res.status(201).json(moi);
  },
);

// 2. Quản trị xem danh sách khiếu nại, lọc theo trạng thái (không gửi = tất cả). Mới nhất lên đầu.
khieuNaiRouter.get(
  "/khieu-nai",
  canDangNhap,
  chiCho("QUAN_TRI"),
  async (req, res) => {
    const trangThai = req.query.trangThai;
    if (trangThai !== undefined && !TRANG_THAI.includes(trangThai as string)) {
      throw loi.saiDuLieu(`Trạng thái phải là một trong: ${TRANG_THAI.join(", ")}`, "trangThai");
    }

    const { rows } = await pool.query(
      `SELECT kn.*,
              kh.ho_ten AS ten_khach,
              dv.ten    AS ten_dich_vu,
              pc.tho_id,
              th.ho_ten AS ten_tho
       FROM khieu_nai kn
       JOIN yeu_cau yc    ON yc.id = kn.yeu_cau_id
       JOIN dich_vu dv    ON dv.id = yc.dich_vu_id
       JOIN nguoi_dung kh ON kh.id = kn.khach_id
       LEFT JOIN phan_cong pc  ON pc.yeu_cau_id = kn.yeu_cau_id AND pc.trang_thai = 'DA_NHAN'
       LEFT JOIN nguoi_dung th ON th.id = pc.tho_id
       WHERE $1::text IS NULL OR kn.trang_thai = $1
       ORDER BY kn.tao_luc DESC, kn.id DESC`,
      [trangThai ?? null],
    );

    res.json(rows);
  },
);

// 3. Quản trị nhận xử lý (DANG_XU_LY) hoặc chốt kết quả (DA_XU_LY, bắt buộc ghi quyết định).
// Server tự ghi ai xử lý và lúc nào, app không gửi lên.
khieuNaiRouter.patch(
  "/khieu-nai/:id/quyet-dinh",
  canDangNhap,
  chiCho("QUAN_TRI"),
  async (req, res) => {
    const id = Number(req.params.id);
    const { trang_thai, quyet_dinh } = req.body ?? {};

    if (!Number.isInteger(id) || id <= 0 || id > 2147483647) {
      throw loi.saiDuLieu("Mã khiếu nại phải là số nguyên dương", "id");
    }
    if (trang_thai !== "DANG_XU_LY" && trang_thai !== "DA_XU_LY") {
      throw loi.saiDuLieu("Trạng thái phải là DANG_XU_LY hoặc DA_XU_LY", "trang_thai");
    }
    const quyetDinh = trang_thai === "DA_XU_LY"
      ? docChu(quyet_dinh, "quyet_dinh", 2000)
      : (typeof quyet_dinh === "string" && quyet_dinh.trim() !== "" ? docChu(quyet_dinh, "quyet_dinh", 2000) : null);

    const khieuNai = await giaoDich(async (client) => {
      // Khóa dòng: 2 quản trị bấm cùng lúc thì người sau thấy trạng thái mới, không ghi đè.
      const { rows: [cu] } = await client.query(
        "SELECT trang_thai FROM khieu_nai WHERE id = $1 FOR UPDATE",
        [id],
      );
      if (!cu) throw loi.khongTimThay("Không tìm thấy khiếu nại");
      if (cu.trang_thai === "DA_XU_LY") throw loi.xungDot("Khiếu nại đã xử lý xong, không sửa được");

      const { rows: [moi] } = await client.query(
        `UPDATE khieu_nai
         SET trang_thai = $2,
             quyet_dinh = COALESCE($3, quyet_dinh),
             xu_ly_boi  = $4,
             xu_ly_luc  = now()
         WHERE id = $1
         RETURNING *`,
        [id, trang_thai, quyetDinh, req.nguoiDung!.id],
      );
      return moi;
    });

    res.json(khieuNai);
  },
);

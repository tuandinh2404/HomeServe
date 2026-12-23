import { Router } from "express";

import type pg from "pg";

import { giaoDich, pool } from "../db.js";
import { loi } from "../loi.js";
import { canDangNhap, chiCho } from "../middleware/xacThuc.js";

export const baoGiaRouter = Router();

const SO_NGUYEN_TOI_DA = 2147483647;

function laSoNguyenDuong(giaTri: unknown): giaTri is number {
  return (
    typeof giaTri === "number" &&
    Number.isInteger(giaTri) &&
    giaTri > 0 &&
    giaTri <= SO_NGUYEN_TOI_DA
  );
}

const LOAI_DONG = ["VAT_TU", "CONG_THO", "PHI_KHAC"];

// Chữ tùy chọn: bỏ trống → null; quá dài → lỗi.
function docChuTuyChon(giaTri: unknown, toiDa: number, truong: string): string | null {
  if (giaTri === undefined || giaTri === null) return null;
  if (typeof giaTri !== "string") throw loi.saiDuLieu("Phải là chữ", truong);
  const chu = giaTri.trim();
  if (chu.length > toiDa) throw loi.saiDuLieu(`Tối đa ${toiDa} ký tự`, truong);
  return chu || null;
}

// Đọc phần nội dung của 1 dòng báo giá (dùng chung cho thêm và sửa).
// "loai" không gửi thì coi là CONG_THO (app cũ chưa có ô này).
function docDong(body: Record<string, unknown>) {
  const { hang_muc, so_luong, don_gia } = body;
  const loai = body.loai ?? "CONG_THO";

  for (const [truong, giaTri] of [
    ["so_luong", so_luong],
    ["don_gia", don_gia],
  ] as const) {
    if (!laSoNguyenDuong(giaTri)) {
      throw loi.saiDuLieu("Giá trị phải là số nguyên dương", truong);
    }
  }

  if (typeof hang_muc !== "string") {
    throw loi.saiDuLieu("Hạng mục phải là chữ", "hang_muc");
  }

  const tenHangMuc = hang_muc.trim();
  if (!tenHangMuc || tenHangMuc.length > 200) {
    throw loi.saiDuLieu("Hạng mục phải dài từ 1 đến 200 ký tự", "hang_muc");
  }

  if (typeof loai !== "string" || !LOAI_DONG.includes(loai)) {
    throw loi.saiDuLieu("Loại phải là VAT_TU, CONG_THO hoặc PHI_KHAC", "loai");
  }

  if ((so_luong as number) * (don_gia as number) > SO_NGUYEN_TOI_DA) {
    throw loi.saiDuLieu("Thành tiền vượt mức cơ sở dữ liệu có thể lưu");
  }

  return {
    hangMuc: tenHangMuc,
    loai,
    soLuong: so_luong as number,
    donGia: don_gia as number,
    donVi: docChuTuyChon(body.don_vi, 20, "don_vi"),
    ghiChu: docChuTuyChon(body.ghi_chu, 300, "ghi_chu"),
  };
}

// Thợ thêm một hạng mục báo giá cho việc mình đang làm.
// Gửi: { yeu_cau_id, dich_vu_id, hang_muc, so_luong, don_gia, loai?, don_vi?, ghi_chu? }
baoGiaRouter.post(
  "/bao-gia-chi-tiet",
  canDangNhap,
  chiCho("THO"),
  async (req, res) => {
    const body = req.body ?? {};
    const { yeu_cau_id, dich_vu_id } = body;
    const thoId = req.nguoiDung!.id;

    for (const [truong, giaTri] of [
      ["yeu_cau_id", yeu_cau_id],
      ["dich_vu_id", dich_vu_id],
    ] as const) {
      if (!laSoNguyenDuong(giaTri)) {
        throw loi.saiDuLieu("Giá trị phải là số nguyên dương", truong);
      }
    }

    const dong = docDong(body);

    const baoGia = await giaoDich(async (client) => {
      const { rows: [yeuCau] } = await client.query(
        `SELECT yc.trang_thai
         FROM yeu_cau yc
         JOIN phan_cong pc ON pc.yeu_cau_id = yc.id
         WHERE yc.id = $1
           AND pc.tho_id = $2
           AND pc.trang_thai = 'DA_NHAN'
         FOR UPDATE OF yc`,
        [yeu_cau_id, thoId],
      );

      if (!yeuCau) {
        throw loi.khongTimThay("Không tìm thấy công việc bạn đã nhận");
      }

      if (yeuCau.trang_thai !== "DANG_LAM") {
        throw loi.xungDot("Chỉ được thêm báo giá khi yêu cầu đang làm");
      }

      const { rows: [ketQua] } = await client.query(
        `INSERT INTO bao_gia_chi_tiet
           (yeu_cau_id, tho_id, dich_vu_id, hang_muc, so_luong, don_gia, vuot_tran, loai, don_vi, ghi_chu)
         SELECT $1, $2, dv.id, $4, $5, $6::integer, $6::integer > dv.gia_tran, $7, $8, $9
         FROM dich_vu dv
         WHERE dv.id = $3
         RETURNING *`,
        [yeu_cau_id, thoId, dich_vu_id, dong.hangMuc, dong.soLuong, dong.donGia, dong.loai, dong.donVi, dong.ghiChu],
      );

      if (!ketQua) {
        throw loi.khongTimThay("Không tìm thấy dịch vụ của hạng mục");
      }

      return ketQua;
    });

    res.status(201).json(baoGia);
  },
);

// Quản trị xem báo giá. Mặc định lấy các dòng vượt trần và chưa xem xét.
baoGiaRouter.get(
  "/bao-gia-chi-tiet",
  canDangNhap,
  chiCho("QUAN_TRI"),
  async (req, res) => {
    const vuotTran = req.query.vuotTran ?? "true";
    const daXemXet = req.query.daXemXet ?? "false";

    if (vuotTran !== "true" && vuotTran !== "false") {
      throw loi.saiDuLieu("Chỉ nhận true hoặc false", "vuotTran");
    }

    if (daXemXet !== "true" && daXemXet !== "false") {
      throw loi.saiDuLieu("Chỉ nhận true hoặc false", "daXemXet");
    }

    const { rows } = await pool.query(
      `SELECT bg.*, dv.ten AS ten_dich_vu, dv.gia_tran
       FROM bao_gia_chi_tiet bg
       JOIN dich_vu dv ON dv.id = bg.dich_vu_id
       WHERE bg.vuot_tran = $1 AND bg.da_xem_xet = $2
       ORDER BY bg.tao_luc DESC, bg.id DESC`,
      [vuotTran === "true", daXemXet === "true"],
    );

    res.json(rows);
  },
);

// Quản trị đánh dấu đã xem xét báo giá vượt trần.
baoGiaRouter.patch(
  "/bao-gia-chi-tiet/:id/xem-xet",
  canDangNhap,
  chiCho("QUAN_TRI"),
  async (req, res) => {
    const id = Number(req.params.id);

    if (!laSoNguyenDuong(id)) {
      throw loi.saiDuLieu("Mã báo giá phải là số nguyên dương", "id");
    }

    const { rows: [baoGia] } = await pool.query(
      `UPDATE bao_gia_chi_tiet
       SET da_xem_xet = true,
           xem_xet_boi = $2,
           xem_xet_luc = now()
       WHERE id = $1 AND vuot_tran = true AND da_xem_xet = false
       RETURNING *`,
      [id, req.nguoiDung!.id],
    );

    if (!baoGia) {
      throw loi.xungDot("Báo giá không có trong danh sách cần xem xét");
    }

    res.json(baoGia);
  },
);

// Khóa và kiểm tra 1 dòng báo giá trước khi thợ sửa / xóa. Gọi TRONG giaoDich.
// Chỉ được đụng dòng của mình, khi đơn đang làm, và quản trị CHƯA xem xét dòng đó.
async function khoaDongCuaTho(client: pg.PoolClient, id: number, thoId: number) {
  const { rows: [dong] } = await client.query(
    `SELECT bg.da_xem_xet, yc.trang_thai
     FROM bao_gia_chi_tiet bg
     JOIN yeu_cau yc ON yc.id = bg.yeu_cau_id
     JOIN phan_cong pc ON pc.yeu_cau_id = yc.id AND pc.tho_id = bg.tho_id AND pc.trang_thai = 'DA_NHAN'
     WHERE bg.id = $1 AND bg.tho_id = $2
     FOR UPDATE OF bg`,
    [id, thoId],
  );

  if (!dong) {
    throw loi.khongTimThay("Không tìm thấy dòng báo giá của bạn");
  }

  if (dong.trang_thai !== "DANG_LAM") {
    throw loi.xungDot("Chỉ sửa được báo giá khi yêu cầu đang làm");
  }

  if (dong.da_xem_xet) {
    throw loi.xungDot("Quản trị đã xem xét dòng này, không sửa được nữa");
  }
}

function docId(chuoi: unknown): number {
  const id = Number(chuoi);
  if (!laSoNguyenDuong(id)) {
    throw loi.saiDuLieu("Mã báo giá phải là số nguyên dương", "id");
  }
  return id;
}

// Thợ sửa 1 dòng. Gửi lại đủ nội dung dòng như lúc thêm (trừ yeu_cau_id, dich_vu_id).
// Máy chủ tính lại vuot_tran theo đơn giá mới.
baoGiaRouter.patch(
  "/bao-gia-chi-tiet/:id",
  canDangNhap,
  chiCho("THO"),
  async (req, res) => {
    const id = docId(req.params.id);
    const dong = docDong(req.body ?? {});
    const thoId = req.nguoiDung!.id;

    const baoGia = await giaoDich(async (client) => {
      await khoaDongCuaTho(client, id, thoId);

      const { rows: [ketQua] } = await client.query(
        `UPDATE bao_gia_chi_tiet bg
         SET hang_muc = $2, so_luong = $3, don_gia = $4::integer,
             vuot_tran = $4::integer > dv.gia_tran,
             loai = $5, don_vi = $6, ghi_chu = $7
         FROM dich_vu dv
         WHERE bg.id = $1 AND dv.id = bg.dich_vu_id
         RETURNING bg.*`,
        [id, dong.hangMuc, dong.soLuong, dong.donGia, dong.loai, dong.donVi, dong.ghiChu],
      );

      return ketQua;
    });

    res.json(baoGia);
  },
);

// Thợ xóa 1 dòng (cùng điều kiện như sửa).
baoGiaRouter.delete(
  "/bao-gia-chi-tiet/:id",
  canDangNhap,
  chiCho("THO"),
  async (req, res) => {
    const id = docId(req.params.id);
    const thoId = req.nguoiDung!.id;

    await giaoDich(async (client) => {
      await khoaDongCuaTho(client, id, thoId);
      await client.query("DELETE FROM bao_gia_chi_tiet WHERE id = $1", [id]);
    });

    res.json({ thong_bao: "Đã xóa dòng báo giá", id });
  },
);

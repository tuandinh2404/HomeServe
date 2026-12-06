import { Router } from "express";

import { giaoDich, pool } from "../db.js";
import { loi } from "../loi.js";
import { canDangNhap, chiCho } from "../middleware/xacThuc.js";

// Công nợ hoa hồng của thợ. Phụ trách: Tuấn.
//   GET  /cong-no                    danh sách mọi thợ + số còn nợ
//   GET  /tho/:id/cong-no            chi tiết 1 thợ + lịch sử thanh toán, lịch sử nộp
//   POST /tho/:id/nop-hoa-hong       quản trị ghi nhận thợ đã nộp tiền
// Cách tính (mọi số là VND, số nguyên):
//   hoa_hong_phat_sinh = tổng thanh_toan.hoa_hong_san của các yêu cầu thợ ĐÃ NHẬN làm
//   da_nop             = tổng nop_hoa_hong.so_tien của thợ
//   con_no             = hoa_hong_phat_sinh - da_nop
export const congNoRouter = Router();

// Số dòng lịch sử tối đa trả về trong màn chi tiết. Muốn xem nhiều hơn thì tăng số này.
const LICH_SU_TOI_DA = 50;
// Một lần nộp tối đa (tránh gõ nhầm thừa số 0). Cột so_tien là INTEGER nên không được vượt 2.147.483.647.
const NOP_TOI_DA = 100_000_000;

// Câu SQL tính công nợ cho MỌI thợ, dùng chung cho danh sách và chi tiết.
// SUM trả về kiểu bigint → node-pg đưa về chuỗi, nên ép ::float8 ở cuối để app nhận được SỐ.
const SQL_CONG_NO = `
  SELECT nd.id AS tho_id, nd.ho_ten, nd.sdt,
         COALESCE(ps.so_don, 0)::int                                     AS so_don_da_thanh_toan,
         COALESCE(ps.doanh_thu, 0)::float8                               AS tong_doanh_thu,
         COALESCE(ps.hoa_hong, 0)::float8                                AS hoa_hong_phat_sinh,
         COALESCE(np.da_nop, 0)::float8                                  AS da_nop,
         (COALESCE(ps.hoa_hong, 0) - COALESCE(np.da_nop, 0))::float8     AS con_no
  FROM nguoi_dung nd
  LEFT JOIN (
    SELECT pc.tho_id, COUNT(*) AS so_don, SUM(tt.tong_tien) AS doanh_thu, SUM(tt.hoa_hong_san) AS hoa_hong
    FROM thanh_toan tt
    JOIN phan_cong pc ON pc.yeu_cau_id = tt.yeu_cau_id AND pc.trang_thai = 'DA_NHAN'
    GROUP BY pc.tho_id
  ) ps ON ps.tho_id = nd.id
  LEFT JOIN (
    SELECT tho_id, SUM(so_tien) AS da_nop FROM nop_hoa_hong GROUP BY tho_id
  ) np ON np.tho_id = nd.id
  WHERE nd.vai_tro = 'THO'`;

// :id trên đường dẫn phải là số nguyên dương
function docIdTho(giaTri: unknown): number {
  if (typeof giaTri !== "string" || !/^\d+$/.test(giaTri)) throw loi.saiDuLieu("ID phải là số nguyên dương", "id");
  const id = Number(giaTri);
  if (id < 1 || id > 2147483647) throw loi.saiDuLieu("ID phải là số nguyên dương", "id");
  return id;
}

// GET /cong-no?conNo=true — QUAN_TRI. conNo=true: chỉ thợ còn nợ.
// → { tong_con_no, du_lieu: [{ tho_id, ho_ten, sdt, so_don_da_thanh_toan, tong_doanh_thu,
//                              hoa_hong_phat_sinh, da_nop, con_no }] }   (còn nợ nhiều nhất lên đầu)
congNoRouter.get("/cong-no", canDangNhap, chiCho("QUAN_TRI"), async (req, res) => {
  const chiConNo = req.query.conNo === "true";
  const { rows } = await pool.query(
    `SELECT * FROM (${SQL_CONG_NO}) cn
     ${chiConNo ? "WHERE cn.con_no > 0" : ""}
     ORDER BY cn.con_no DESC, cn.ho_ten`,
  );
  const tongConNo = rows.reduce((s, r) => s + Math.max(r.con_no, 0), 0);
  res.json({ tong_con_no: tongConNo, du_lieu: rows });
});

// GET /tho/:id/cong-no — QUAN_TRI.
// → { tho_id, ho_ten, sdt, so_don_da_thanh_toan, tong_doanh_thu, hoa_hong_phat_sinh, da_nop, con_no,
//     thanh_toan: [{ yeu_cau_id, ten_dich_vu, tong_tien, ti_le_hoa_hong, hoa_hong_san, hinh_thuc, thoi_diem }],
//     lich_su_nop: [{ id, so_tien, ngay_nop, ghi_chu, nguoi_ghi }] }      (mới nhất lên đầu)
congNoRouter.get("/tho/:id/cong-no", canDangNhap, chiCho("QUAN_TRI"), async (req, res) => {
  const thoId = docIdTho(req.params.id);

  const { rows } = await pool.query(`SELECT * FROM (${SQL_CONG_NO}) cn WHERE cn.tho_id = $1`, [thoId]);
  if (rows.length === 0) throw loi.khongTimThay("Không tìm thấy thợ");

  const { rows: thanhToan } = await pool.query(
    `SELECT tt.yeu_cau_id, dv.ten AS ten_dich_vu, tt.tong_tien, tt.ti_le_hoa_hong::float8 AS ti_le_hoa_hong,
            tt.hoa_hong_san, tt.hinh_thuc, tt.thoi_diem
     FROM thanh_toan tt
     JOIN phan_cong pc ON pc.yeu_cau_id = tt.yeu_cau_id AND pc.trang_thai = 'DA_NHAN'
     JOIN yeu_cau yc   ON yc.id = tt.yeu_cau_id
     JOIN dich_vu dv   ON dv.id = yc.dich_vu_id
     WHERE pc.tho_id = $1
     ORDER BY tt.thoi_diem DESC
     LIMIT $2`,
    [thoId, LICH_SU_TOI_DA],
  );
  const { rows: lichSuNop } = await pool.query(
    `SELECT n.id, n.so_tien, n.ngay_nop, n.ghi_chu, qt.ho_ten AS nguoi_ghi
     FROM nop_hoa_hong n
     LEFT JOIN nguoi_dung qt ON qt.id = n.ghi_boi
     WHERE n.tho_id = $1
     ORDER BY n.ngay_nop DESC, n.id DESC
     LIMIT $2`,
    [thoId, LICH_SU_TOI_DA],
  );

  res.json({ ...rows[0], thanh_toan: thanhToan, lich_su_nop: lichSuNop });
});

// POST /tho/:id/nop-hoa-hong — QUAN_TRI ghi nhận thợ đã nộp tiền hoa hồng.
// Gửi: { "so_tien": 150000, "ghi_chu": "Chuyển khoản 05/12" }
// → 201 { nop: { id, tho_id, so_tien, ngay_nop, ghi_chu, ghi_boi }, cong_no: { hoa_hong_phat_sinh, da_nop, con_no } }
// KHÔNG cho nộp quá số còn nợ (409), để công nợ không bao giờ âm vì gõ nhầm.
congNoRouter.post("/tho/:id/nop-hoa-hong", canDangNhap, chiCho("QUAN_TRI"), async (req, res) => {
  const thoId = docIdTho(req.params.id);
  const soTien = req.body?.so_tien;
  const ghiChuGoc = req.body?.ghi_chu;

  if (!Number.isInteger(soTien) || soTien <= 0) {
    throw loi.saiDuLieu("Số tiền phải là số nguyên dương (VND)", "so_tien");
  }
  if (soTien > NOP_TOI_DA) {
    throw loi.saiDuLieu(`Một lần nộp tối đa ${NOP_TOI_DA.toLocaleString("vi-VN")} đ`, "so_tien");
  }
  if (ghiChuGoc !== undefined && ghiChuGoc !== null && typeof ghiChuGoc !== "string") {
    throw loi.saiDuLieu("Ghi chú phải là chữ", "ghi_chu");
  }
  const ghiChu = typeof ghiChuGoc === "string" && ghiChuGoc.trim() ? ghiChuGoc.trim() : null;

  const ketQua = await giaoDich(async (client) => {
    // Khóa dòng của thợ: 2 quản trị cùng ghi nộp 1 lúc thì người sau phải chờ người trước xong,
    // nên không thể cùng "thấy" còn nợ rồi cùng ghi → nộp vượt số nợ.
    const { rows: tho } = await client.query(
      "SELECT id FROM nguoi_dung WHERE id = $1 AND vai_tro = 'THO' FOR UPDATE",
      [thoId],
    );
    if (tho.length === 0) throw loi.khongTimThay("Không tìm thấy thợ");

    const { rows: truoc } = await client.query(
      `SELECT hoa_hong_phat_sinh, da_nop, con_no FROM (${SQL_CONG_NO}) cn WHERE cn.tho_id = $1`,
      [thoId],
    );
    const conNo = truoc[0].con_no as number;
    if (soTien > conNo) {
      throw loi.xungDot(
        conNo > 0
          ? `Số tiền lớn hơn công nợ còn lại (${conNo.toLocaleString("vi-VN")} đ)`
          : "Thợ này không còn nợ hoa hồng",
        "so_tien",
      );
    }

    const { rows: nop } = await client.query(
      `INSERT INTO nop_hoa_hong (tho_id, so_tien, ghi_chu, ghi_boi)
       VALUES ($1, $2, $3, $4)
       RETURNING id, tho_id, so_tien, ngay_nop, ghi_chu, ghi_boi`,
      [thoId, soTien, ghiChu, req.nguoiDung!.id],
    );
    return {
      nop: nop[0],
      cong_no: {
        hoa_hong_phat_sinh: truoc[0].hoa_hong_phat_sinh,
        da_nop: truoc[0].da_nop + soTien,
        con_no: conNo - soTien,
      },
    };
  });

  res.status(201).json(ketQua);
});

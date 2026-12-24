import { Router } from "express";

import { pool } from "../db.js";
import { loi } from "../loi.js";
import { canDangNhap, chiCho } from "../middleware/xacThuc.js";
import { SQL_TEN_NGHE } from "./hoSoTho.js";

// 3 báo cáo cho quản trị (app Android vẽ biểu đồ). Phụ trách: Tuấn.
//   GET /bao-cao/dich-vu-pho-bien?tu=&den=&soLuong=
//   GET /bao-cao/thoi-gian-phan-hoi?tu=&den=
//   GET /bao-cao/tho-bi-khieu-nai?tu=&den=&soLuong=
// Chi tiết dữ liệu trả về: xem api.md.
export const baoCaoRouter = Router();

// Không gửi tu/den thì lấy chừng này ngày gần nhất (tính cả hôm nay)
const SO_NGAY_MAC_DINH = 30;
// Khoảng xem dài nhất cho phép. Muốn xem dài hơn thì tăng số này.
const SO_NGAY_TOI_DA = 366;
// Danh sách "top": mặc định và tối đa bao nhiêu dòng
const TOP_MAC_DINH = 10;
const TOP_TOI_DA = 50;

const MOT_NGAY_MS = 24 * 60 * 60 * 1000;
// Giờ Việt Nam = UTC+7. Ngày "2026-12-01" nghĩa là từ 00:00 tới hết 23:59 giờ Việt Nam.
const LECH_GIO_VN_MS = 7 * 60 * 60 * 1000;

// "2026-12-01" → mốc 00:00 giờ Việt Nam của ngày đó. Sai định dạng / ngày không có thật → null
function dauNgayVN(chuoi: string): Date | null {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(chuoi)) return null;
  const moc = new Date(`${chuoi}T00:00:00+07:00`);
  if (Number.isNaN(moc.getTime())) return null;
  // Chặn ngày "tràn" như 2026-02-31 (JS tự đổi thành 03/03): đổi ngược lại phải ra đúng chuỗi cũ
  if (ngayVN(moc) !== chuoi) return null;
  return moc;
}

// Mốc thời gian → chuỗi "YYYY-MM-DD" theo giờ Việt Nam
function ngayVN(moc: Date): string {
  return new Date(moc.getTime() + LECH_GIO_VN_MS).toISOString().slice(0, 10);
}

// Đọc ?tu=YYYY-MM-DD&den=YYYY-MM-DD. Trả về:
//   batDau  = 00:00 ngày "tu"           (lấy từ mốc này)
//   ketThuc = 00:00 ngày SAU ngày "den" (lấy tới TRƯỚC mốc này → trọn ngày "den")
function docKhoangNgay(query: Record<string, unknown>) {
  const homNay = ngayVN(new Date());
  const tuChuoi = typeof query.tu === "string" && query.tu ? query.tu : null;
  const denChuoi = typeof query.den === "string" && query.den ? query.den : homNay;

  const den = dauNgayVN(denChuoi);
  if (!den) throw loi.saiDuLieu("Ngày phải có dạng YYYY-MM-DD", "den");

  const tu = tuChuoi ? dauNgayVN(tuChuoi) : new Date(den.getTime() - (SO_NGAY_MAC_DINH - 1) * MOT_NGAY_MS);
  if (!tu) throw loi.saiDuLieu("Ngày phải có dạng YYYY-MM-DD", "tu");
  if (tu > den) throw loi.saiDuLieu("Ngày bắt đầu phải trước hoặc bằng ngày kết thúc", "tu");

  const soNgay = Math.round((den.getTime() - tu.getTime()) / MOT_NGAY_MS) + 1;
  if (soNgay > SO_NGAY_TOI_DA) {
    throw loi.saiDuLieu(`Chỉ xem tối đa ${SO_NGAY_TOI_DA} ngày một lần`, "tu");
  }

  return {
    tu: ngayVN(tu),
    den: denChuoi,
    batDau: tu,
    ketThuc: new Date(den.getTime() + MOT_NGAY_MS),
  };
}

// Đọc ?soLuong= cho danh sách top
function docSoLuong(giaTri: unknown): number {
  if (giaTri === undefined || giaTri === "") return TOP_MAC_DINH;
  if (typeof giaTri !== "string" || !/^\d+$/.test(giaTri)) {
    throw loi.saiDuLieu(`Phải là số nguyên từ 1 đến ${TOP_TOI_DA}`, "soLuong");
  }
  const so = Number(giaTri);
  if (so < 1 || so > TOP_TOI_DA) throw loi.saiDuLieu(`Phải là số nguyên từ 1 đến ${TOP_TOI_DA}`, "soLuong");
  return so;
}

// ---------------------------------------------------------------------------
// 1. Dịch vụ phổ biến: dịch vụ được ĐẶT nhiều nhất (đếm yêu cầu tạo trong khoảng ngày)
// → { tu, den, tong_yeu_cau,
//     du_lieu: [{ dich_vu_id, ten_dich_vu, ten_danh_muc, so_yeu_cau, so_hoan_tat, so_huy }] }
// ---------------------------------------------------------------------------
baoCaoRouter.get("/bao-cao/dich-vu-pho-bien", canDangNhap, chiCho("QUAN_TRI"), async (req, res) => {
  const k = docKhoangNgay(req.query);
  const soLuong = docSoLuong(req.query.soLuong);

  const { rows } = await pool.query(
    `SELECT dv.id AS dich_vu_id, dv.ten AS ten_dich_vu, dm.ten AS ten_danh_muc,
            COUNT(*)::int                                              AS so_yeu_cau,
            COUNT(*) FILTER (WHERE yc.trang_thai = 'HOAN_TAT')::int    AS so_hoan_tat,
            COUNT(*) FILTER (WHERE yc.trang_thai = 'HUY')::int         AS so_huy
     FROM yeu_cau yc
     JOIN dich_vu dv     ON dv.id = yc.dich_vu_id
     JOIN danh_muc_dv dm ON dm.id = dv.danh_muc_id
     WHERE yc.tao_luc >= $1 AND yc.tao_luc < $2
     GROUP BY dv.id, dv.ten, dm.ten
     ORDER BY so_yeu_cau DESC, dv.ten
     LIMIT $3`,
    [k.batDau, k.ketThuc, soLuong],
  );
  // Tổng của TẤT CẢ dịch vụ (không chỉ top) để app tính phần trăm
  const { rows: tong } = await pool.query(
    "SELECT COUNT(*)::int AS n FROM yeu_cau WHERE tao_luc >= $1 AND tao_luc < $2",
    [k.batDau, k.ketThuc],
  );

  res.json({ tu: k.tu, den: k.den, tong_yeu_cau: tong[0].n, du_lieu: rows });
});

// ---------------------------------------------------------------------------
// 2. Thời gian phản hồi (đơn vị: PHÚT, làm tròn 1 số lẻ). Đo 2 chặng:
//   - quản trị: từ lúc khách tạo yêu cầu → lần phân công ĐẦU TIÊN (theo ngày tạo yêu cầu)
//   - thợ:      từ lúc được phân công → lúc thợ trả lời nhận / từ chối (theo ngày phân công)
// → { tu, den,
//     tong_quan: { so_yeu_cau_da_phan_cong, tb_phut_phan_cong, so_yeu_cau_chua_phan_cong,
//                  so_luot_tho_tra_loi, tb_phut_tho_tra_loi, so_luot_tho_chua_tra_loi },
//     theo_ngay: [{ ngay, so_yeu_cau_da_phan_cong, tb_phut_phan_cong,
//                   so_luot_tho_tra_loi, tb_phut_tho_tra_loi }] }
// theo_ngay có ĐỦ mọi ngày trong khoảng (ngày không có dữ liệu: số = 0, trung bình = null)
// để biểu đồ đường có trục ngày liền mạch.
// ---------------------------------------------------------------------------
baoCaoRouter.get("/bao-cao/thoi-gian-phan-hoi", canDangNhap, chiCho("QUAN_TRI"), async (req, res) => {
  const k = docKhoangNgay(req.query);

  // "ngày" theo giờ Việt Nam: đổi về giờ UTC rồi cộng 7 tiếng (không phụ thuộc múi giờ của máy chủ CSDL)
  const { rows } = await pool.query(
    `WITH ngay AS (
       SELECT to_char(d, 'YYYY-MM-DD') AS ngay
       FROM generate_series($3::date, $4::date, interval '1 day') AS d
     ),
     quan_tri AS (
       SELECT to_char((yc.tao_luc AT TIME ZONE 'UTC') + interval '7 hours', 'YYYY-MM-DD') AS ngay,
              EXTRACT(EPOCH FROM (MIN(pc.phan_cong_luc) - yc.tao_luc)) / 60 AS phut
       FROM yeu_cau yc
       JOIN phan_cong pc ON pc.yeu_cau_id = yc.id
       WHERE yc.tao_luc >= $1 AND yc.tao_luc < $2
       GROUP BY yc.id, yc.tao_luc
     ),
     tho AS (
       SELECT to_char((pc.phan_cong_luc AT TIME ZONE 'UTC') + interval '7 hours', 'YYYY-MM-DD') AS ngay,
              EXTRACT(EPOCH FROM (pc.nhan_luc - pc.phan_cong_luc)) / 60 AS phut
       FROM phan_cong pc
       WHERE pc.phan_cong_luc >= $1 AND pc.phan_cong_luc < $2 AND pc.nhan_luc IS NOT NULL
     )
     SELECT n.ngay,
            (SELECT COUNT(*) FROM quan_tri q WHERE q.ngay = n.ngay)::int                       AS so_yeu_cau_da_phan_cong,
            (SELECT ROUND(AVG(q.phut)::numeric, 1) FROM quan_tri q WHERE q.ngay = n.ngay)::float8 AS tb_phut_phan_cong,
            (SELECT COUNT(*) FROM tho t WHERE t.ngay = n.ngay)::int                            AS so_luot_tho_tra_loi,
            (SELECT ROUND(AVG(t.phut)::numeric, 1) FROM tho t WHERE t.ngay = n.ngay)::float8   AS tb_phut_tho_tra_loi
     FROM ngay n
     ORDER BY n.ngay`,
    [k.batDau, k.ketThuc, k.tu, k.den],
  );

  const { rows: tq } = await pool.query(
    `SELECT
       (SELECT ROUND(AVG(EXTRACT(EPOCH FROM (dau.pc_luc - dau.tao_luc)) / 60)::numeric, 1)
          FROM (SELECT yc.tao_luc, MIN(pc.phan_cong_luc) AS pc_luc
                FROM yeu_cau yc JOIN phan_cong pc ON pc.yeu_cau_id = yc.id
                WHERE yc.tao_luc >= $1 AND yc.tao_luc < $2
                GROUP BY yc.id, yc.tao_luc) dau)::float8                                       AS tb_phut_phan_cong,
       (SELECT COUNT(*) FROM yeu_cau yc
          WHERE yc.tao_luc >= $1 AND yc.tao_luc < $2
            AND yc.trang_thai <> 'HUY'
            AND NOT EXISTS (SELECT 1 FROM phan_cong pc WHERE pc.yeu_cau_id = yc.id))::int        AS so_yeu_cau_chua_phan_cong,
       (SELECT ROUND(AVG(EXTRACT(EPOCH FROM (pc.nhan_luc - pc.phan_cong_luc)) / 60)::numeric, 1)
          FROM phan_cong pc
          WHERE pc.phan_cong_luc >= $1 AND pc.phan_cong_luc < $2
            AND pc.nhan_luc IS NOT NULL)::float8                                                 AS tb_phut_tho_tra_loi,
       (SELECT COUNT(*) FROM phan_cong pc
          WHERE pc.phan_cong_luc >= $1 AND pc.phan_cong_luc < $2
            AND pc.nhan_luc IS NULL)::int                                                        AS so_luot_tho_chua_tra_loi`,
    [k.batDau, k.ketThuc],
  );

  const tongQuan = {
    so_yeu_cau_da_phan_cong: rows.reduce((s, r) => s + r.so_yeu_cau_da_phan_cong, 0),
    tb_phut_phan_cong: tq[0].tb_phut_phan_cong,
    so_yeu_cau_chua_phan_cong: tq[0].so_yeu_cau_chua_phan_cong,
    so_luot_tho_tra_loi: rows.reduce((s, r) => s + r.so_luot_tho_tra_loi, 0),
    tb_phut_tho_tra_loi: tq[0].tb_phut_tho_tra_loi,
    so_luot_tho_chua_tra_loi: tq[0].so_luot_tho_chua_tra_loi,
  };

  res.json({ tu: k.tu, den: k.den, tong_quan: tongQuan, theo_ngay: rows });
});

// ---------------------------------------------------------------------------
// 3. Thợ bị khiếu nại nhiều (đếm khiếu nại gửi trong khoảng ngày).
// Khiếu nại thuộc về thợ ĐÃ NHẬN làm yêu cầu đó (phân công trạng thái DA_NHAN).
// → { tu, den, tong_khieu_nai,
//     du_lieu: [{ tho_id, ho_ten, sdt, ten_nghe, diem_tb, so_khieu_nai, so_chua_xu_ly,
//                 so_gia_vuot_tran, so_chat_luong, so_thai_do, so_khac }] }
// ---------------------------------------------------------------------------
baoCaoRouter.get("/bao-cao/tho-bi-khieu-nai", canDangNhap, chiCho("QUAN_TRI"), async (req, res) => {
  const k = docKhoangNgay(req.query);
  const soLuong = docSoLuong(req.query.soLuong);

  const { rows } = await pool.query(
    `SELECT nd.id AS tho_id, nd.ho_ten, nd.sdt, ${SQL_TEN_NGHE} AS ten_nghe, hs.diem_tb::float8 AS diem_tb,
            COUNT(*)::int                                                    AS so_khieu_nai,
            COUNT(*) FILTER (WHERE kn.trang_thai <> 'DA_XU_LY')::int         AS so_chua_xu_ly,
            COUNT(*) FILTER (WHERE kn.loai = 'GIA_VUOT_TRAN')::int           AS so_gia_vuot_tran,
            COUNT(*) FILTER (WHERE kn.loai = 'CHAT_LUONG')::int              AS so_chat_luong,
            COUNT(*) FILTER (WHERE kn.loai = 'THAI_DO')::int                 AS so_thai_do,
            COUNT(*) FILTER (WHERE kn.loai = 'KHAC')::int                    AS so_khac
     FROM khieu_nai kn
     JOIN phan_cong pc      ON pc.yeu_cau_id = kn.yeu_cau_id AND pc.trang_thai = 'DA_NHAN'
     JOIN nguoi_dung nd     ON nd.id = pc.tho_id
     LEFT JOIN ho_so_tho hs ON hs.nguoi_dung_id = nd.id
     WHERE kn.tao_luc >= $1 AND kn.tao_luc < $2
     GROUP BY nd.id, nd.ho_ten, nd.sdt, hs.id, hs.diem_tb
     ORDER BY so_khieu_nai DESC, nd.ho_ten
     LIMIT $3`,
    [k.batDau, k.ketThuc, soLuong],
  );
  const { rows: tong } = await pool.query(
    "SELECT COUNT(*)::int AS n FROM khieu_nai WHERE tao_luc >= $1 AND tao_luc < $2",
    [k.batDau, k.ketThuc],
  );

  res.json({ tu: k.tu, den: k.den, tong_khieu_nai: tong[0].n, du_lieu: rows });
});

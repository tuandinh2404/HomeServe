import { Router } from "express";
import type pg from "pg";

import { giaoDich, pool } from "../db.js";
import { loi } from "../loi.js";
import { canDangNhap, chiCho } from "../middleware/xacThuc.js";

export const hoSoThoRouter = Router();

// ---------------------------------------------------------------------
// Phần dùng chung: nhiều nghề (tho_nghe) + bằng cấp (bang_cap_tho).
// Dùng ở đây, ở /auth/dang-ky-tho và ở chi tiết yêu cầu (khách xem thợ).
// Các đoạn SQL dưới đây cần bảng ho_so_tho đặt bí danh là "hs".
// ---------------------------------------------------------------------

// Mảng nghề [{ id, ten }] của thợ, xếp theo tên.
export const SQL_NGHE = `COALESCE((
    SELECT json_agg(json_build_object('id', dm.id, 'ten', dm.ten) ORDER BY dm.ten)
    FROM tho_nghe tn JOIN danh_muc_dv dm ON dm.id = tn.danh_muc_id
    WHERE tn.ho_so_tho_id = hs.id), '[]'::json)`;

// Tên các nghề nối bằng dấu phẩy, vd "Điện, Máy lạnh" (app cũ đọc ô ten_nghe).
export const SQL_TEN_NGHE = `(
    SELECT string_agg(dm.ten, ', ' ORDER BY dm.ten)
    FROM tho_nghe tn JOIN danh_muc_dv dm ON dm.id = tn.danh_muc_id
    WHERE tn.ho_so_tho_id = hs.id)`;

// Mảng bằng cấp [{ id, loai, ten, noi_cap, nam_cap, anh_url }].
export const SQL_BANG_CAP = `COALESCE((
    SELECT json_agg(json_build_object(
      'id', bc.id, 'loai', bc.loai, 'ten', bc.ten,
      'noi_cap', bc.noi_cap, 'nam_cap', bc.nam_cap, 'anh_url', bc.anh_url) ORDER BY bc.id)
    FROM bang_cap_tho bc WHERE bc.ho_so_tho_id = hs.id), '[]'::json)`;

const LOAI_BANG_CAP = ["BANG_CAP", "CHUNG_CHI", "GIAY_PHEP"];
// Muốn nới giới hạn thì sửa 3 số này.
const NGHE_TOI_DA = 10;
const BANG_CAP_TOI_DA = 10;
const GIOI_THIEU_TOI_DA = 500;

type BangCap = {
  loai: string;
  ten: string;
  noi_cap: string | null;
  nam_cap: number | null;
  anh_url: string | null;
};

function laIdHopLe(giaTri: unknown): giaTri is number {
  return Number.isInteger(giaTri) && (giaTri as number) > 0 && (giaTri as number) <= 2147483647;
}

// Chấp nhận URL HTTPS hoặc bỏ trống.
function docUrl(giaTri: unknown, cot: string): string | null {
  if (giaTri === undefined || giaTri === null || giaTri === "") {
    return null;
  }

  if (typeof giaTri !== "string") {
    throw loi.saiDuLieu("Đường dẫn phải là chuỗi", cot);
  }

  let url: URL;

  try {
    url = new URL(giaTri.trim());
  } catch {
    throw loi.saiDuLieu("Đường dẫn không hợp lệ", cot);
  }

  if (url.protocol !== "https:") {
    throw loi.saiDuLieu("Đường dẫn phải bắt đầu bằng https://", cot);
  }

  return url.href;
}

// Chữ tùy chọn: bỏ trống → null; quá dài → lỗi.
function docChuTuyChon(giaTri: unknown, toiDa: number, cot: string): string | null {
  if (giaTri === undefined || giaTri === null) return null;
  if (typeof giaTri !== "string") throw loi.saiDuLieu("Phải là chữ", cot);
  const chu = giaTri.trim();
  if (chu.length > toiDa) throw loi.saiDuLieu(`Tối đa ${toiDa} ký tự`, cot);
  return chu || null;
}

// "nghe_ids": [1, 3]. App cũ gửi "nghe_id": 1 (một nghề) vẫn nhận.
export function docNgheIds(b: Record<string, unknown>): number[] {
  const mang = b.nghe_ids ?? (b.nghe_id !== undefined ? [b.nghe_id] : undefined);

  if (!Array.isArray(mang) || mang.length === 0) {
    throw loi.saiDuLieu("Chọn ít nhất 1 nghề", "nghe_ids");
  }

  if (mang.length > NGHE_TOI_DA) {
    throw loi.saiDuLieu(`Chọn tối đa ${NGHE_TOI_DA} nghề`, "nghe_ids");
  }

  if (!mang.every(laIdHopLe)) {
    throw loi.saiDuLieu("Mã nghề phải là số nguyên dương", "nghe_ids");
  }

  return [...new Set(mang as number[])];
}

// "bang_cap": [{ "loai", "ten", "noi_cap"?, "nam_cap"?, "anh_url"? }]
export function docBangCap(giaTri: unknown): BangCap[] {
  if (!Array.isArray(giaTri)) {
    throw loi.saiDuLieu("Bằng cấp phải là danh sách", "bang_cap");
  }

  if (giaTri.length > BANG_CAP_TOI_DA) {
    throw loi.saiDuLieu(`Tối đa ${BANG_CAP_TOI_DA} bằng cấp`, "bang_cap");
  }

  const namNay = new Date().getFullYear();

  return giaTri.map((muc: unknown) => {
    if (!muc || typeof muc !== "object" || Array.isArray(muc)) {
      throw loi.saiDuLieu("Mỗi bằng cấp phải là một đối tượng", "bang_cap");
    }

    const m = muc as Record<string, unknown>;

    if (typeof m.loai !== "string" || !LOAI_BANG_CAP.includes(m.loai)) {
      throw loi.saiDuLieu("Loại phải là BANG_CAP, CHUNG_CHI hoặc GIAY_PHEP", "bang_cap");
    }

    const ten = docChuTuyChon(m.ten, 150, "bang_cap");
    if (!ten) throw loi.saiDuLieu("Nhập tên bằng cấp", "bang_cap");

    const namCap = m.nam_cap ?? null;
    if (namCap !== null && (!Number.isInteger(namCap) || (namCap as number) < 1950 || (namCap as number) > namNay)) {
      throw loi.saiDuLieu(`Năm cấp từ 1950 đến ${namNay}`, "bang_cap");
    }

    return {
      loai: m.loai,
      ten,
      noi_cap: docChuTuyChon(m.noi_cap, 150, "bang_cap"),
      nam_cap: namCap as number | null,
      anh_url: docUrl(m.anh_url, "bang_cap"),
    };
  });
}

// Nghề phải có thật. Kiểm tra trước để báo đúng ô, thay vì lỗi khóa ngoại chung chung.
export async function kiemTraNghe(ngheIds: number[]): Promise<void> {
  const { rows } = await pool.query(
    "SELECT count(*)::int AS n FROM danh_muc_dv WHERE id = ANY($1::int[])",
    [ngheIds],
  );

  if (rows[0].n !== ngheIds.length) {
    throw loi.saiDuLieu("Nghề đã chọn không có", "nghe_ids");
  }
}

// Ghi đè danh sách nghề của 1 hồ sơ. Gọi TRONG giaoDich.
export async function luuNghe(client: pg.PoolClient, hoSoId: number, ngheIds: number[]): Promise<void> {
  await client.query("DELETE FROM tho_nghe WHERE ho_so_tho_id = $1", [hoSoId]);
  await client.query(
    "INSERT INTO tho_nghe (ho_so_tho_id, danh_muc_id) SELECT $1, unnest($2::int[])",
    [hoSoId, ngheIds],
  );
}

async function luuBangCap(client: pg.PoolClient, hoSoId: number, bangCap: BangCap[]): Promise<void> {
  await client.query("DELETE FROM bang_cap_tho WHERE ho_so_tho_id = $1", [hoSoId]);
  for (const bc of bangCap) {
    await client.query(
      `INSERT INTO bang_cap_tho (ho_so_tho_id, loai, ten, noi_cap, nam_cap, anh_url)
       VALUES ($1, $2, $3, $4, $5, $6)`,
      [hoSoId, bc.loai, bc.ten, bc.noi_cap, bc.nam_cap, bc.anh_url],
    );
  }
}

// Một hồ sơ đầy đủ (quản trị và chính thợ đó xem). Có giấy tờ tùy thân → KHÔNG dùng cho khách.
const SQL_HO_SO_DAY_DU = `
  SELECT
    hs.id,
    hs.nguoi_dung_id,
    nd.ho_ten,
    nd.email,
    nd.sdt,
    nd.anh_dai_dien_url,
    hs.nghe_id,
    ${SQL_TEN_NGHE} AS ten_nghe,
    ${SQL_NGHE} AS nghe,
    hs.kinh_nghiem_nam,
    hs.gioi_thieu,
    hs.chung_chi_url,
    hs.giay_to_url,
    ${SQL_BANG_CAP} AS bang_cap,
    hs.khu_vuc_id,
    kv.ten AS ten_khu_vuc,
    hs.trang_thai_duyet,
    hs.ly_do_tu_choi,
    hs.diem_tb,
    hs.so_viec,
    hs.tao_luc
  FROM ho_so_tho hs
  JOIN nguoi_dung nd ON nd.id = hs.nguoi_dung_id
  JOIN khu_vuc kv ON kv.id = hs.khu_vuc_id`;

// Quản trị xem hồ sơ thợ, có thể lọc theo trạng thái duyệt.
hoSoThoRouter.get(
  "/ho-so-tho",
  canDangNhap,
  chiCho("QUAN_TRI"),
  async (req, res) => {
    const trangThai = req.query.trangThai;

    if (
      trangThai !== undefined &&
      (
        typeof trangThai !== "string" ||
        !["CHO_DUYET", "DA_DUYET", "TU_CHOI"].includes(trangThai)
      )
    ) {
      throw loi.saiDuLieu(
        "Trạng thái phải là CHO_DUYET, DA_DUYET hoặc TU_CHOI",
        "trangThai",
      );
    }

    const { rows } = await pool.query(
      `${SQL_HO_SO_DAY_DU}
       WHERE ($1::text IS NULL OR hs.trang_thai_duyet = $1)
       ORDER BY hs.tao_luc DESC, hs.id DESC`,
      [trangThai ?? null],
    );

    res.json(rows);
  },
);


// Quản trị duyệt hoặc từ chối hồ sơ thợ.
hoSoThoRouter.patch(
  "/ho-so-tho/:id/duyet",
  canDangNhap,
  chiCho("QUAN_TRI"),
  async (req, res) => {
    const idChuoi = req.params.id;

    if (typeof idChuoi !== "string" || !/^\d+$/.test(idChuoi)) {
      throw loi.saiDuLieu("ID phải là số nguyên dương", "id");
    }

    const id = Number(idChuoi);

    if (!Number.isInteger(id) || id <= 0 || id > 2147483647) {
      throw loi.saiDuLieu("ID phải là số nguyên dương", "id");
    }

    const trangThai = req.body?.trang_thai_duyet;
    const lyDo = req.body?.ly_do_tu_choi;

    if (trangThai !== "DA_DUYET" && trangThai !== "TU_CHOI") {
      throw loi.saiDuLieu(
        "Chỉ được chọn DA_DUYET hoặc TU_CHOI",
        "trang_thai_duyet",
      );
    }

    if (
      lyDo !== undefined &&
      lyDo !== null &&
      typeof lyDo !== "string"
    ) {
      throw loi.saiDuLieu(
        "Lý do từ chối phải là chuỗi",
        "ly_do_tu_choi",
      );
    }

    if (
      trangThai === "TU_CHOI" &&
      (typeof lyDo !== "string" || !lyDo.trim())
    ) {
      throw loi.saiDuLieu(
        "Cần nhập lý do từ chối",
        "ly_do_tu_choi",
      );
    }

    // Chỉ thay đổi hồ sơ đang chờ duyệt.
    const { rows } = await pool.query(
      `UPDATE ho_so_tho
          SET trang_thai_duyet = $1,
              ly_do_tu_choi = $2
        WHERE id = $3
          AND trang_thai_duyet = 'CHO_DUYET'
        RETURNING id, nguoi_dung_id, nghe_id,
                  kinh_nghiem_nam, chung_chi_url, giay_to_url,
                  khu_vuc_id, trang_thai_duyet, ly_do_tu_choi,
                  diem_tb, so_viec, tao_luc`,
      [
        trangThai,
        trangThai === "TU_CHOI" ? lyDo.trim() : null,
        id,
      ],
    );

    if (rows.length === 0) {
      const hoSo = await pool.query(
        "SELECT id FROM ho_so_tho WHERE id = $1",
        [id],
      );

      if (hoSo.rows.length === 0) {
        throw loi.khongTimThay("Không tìm thấy hồ sơ thợ");
      }

      throw loi.xungDot("Hồ sơ không còn ở trạng thái chờ duyệt");
    }

    res.json(rows[0]);
  },
);


// Thợ xem hồ sơ của chính mình (để mở màn sửa hồ sơ với dữ liệu đang có).
hoSoThoRouter.get(
  "/tho/ho-so",
  canDangNhap,
  chiCho("THO"),
  async (req, res) => {
    const { rows } = await pool.query(
      `${SQL_HO_SO_DAY_DU} WHERE hs.nguoi_dung_id = $1`,
      [req.nguoiDung!.id],
    );

    if (rows.length === 0) {
      throw loi.khongTimThay("Bạn chưa có hồ sơ thợ");
    }

    res.json(rows[0]);
  },
);


// Thợ gửi hoặc cập nhật hồ sơ của chính mình → hồ sơ về CHO_DUYET.
// Trường nào KHÔNG gửi thì giữ nguyên (app cũ chỉ gửi nghề, khu vực, kinh nghiệm).
hoSoThoRouter.post(
  "/tho/ho-so",
  canDangNhap,
  chiCho("THO"),
  async (req, res) => {
    const body = req.body;

    if (!body || typeof body !== "object" || Array.isArray(body)) {
      throw loi.saiDuLieu("Dữ liệu phải là một đối tượng JSON");
    }

    const { khu_vuc_id, kinh_nghiem_nam } = body;
    const ngheIds = docNgheIds(body);

    if (!laIdHopLe(khu_vuc_id)) {
      throw loi.saiDuLieu("ID phải là số nguyên dương", "khu_vuc_id");
    }

    if (
      !Number.isInteger(kinh_nghiem_nam) ||
      kinh_nghiem_nam < 0 ||
      kinh_nghiem_nam > 32767
    ) {
      throw loi.saiDuLieu(
        "Số năm kinh nghiệm phải là số nguyên từ 0 đến 32767",
        "kinh_nghiem_nam",
      );
    }

    const co = (truong: string) => Object.hasOwn(body, truong);
    const chungChi = docUrl(body.chung_chi_url, "chung_chi_url");
    const giayTo = docUrl(body.giay_to_url, "giay_to_url");
    const gioiThieu = docChuTuyChon(body.gioi_thieu, GIOI_THIEU_TOI_DA, "gioi_thieu");
    const bangCap = co("bang_cap") ? docBangCap(body.bang_cap) : undefined;

    await kiemTraNghe(ngheIds);

    const khuVuc = await pool.query(
      "SELECT id FROM khu_vuc WHERE id = $1",
      [khu_vuc_id],
    );

    if (khuVuc.rows.length === 0) {
      throw loi.khongTimThay("Không tìm thấy khu vực đã chọn");
    }

    // Lấy ID từ token, không lấy ID người dùng do app gửi lên.
    const nguoiDungId = req.nguoiDung!.id;

    await giaoDich(async (client) => {
      const { rows: [hoSo] } = await client.query(
        `INSERT INTO ho_so_tho
          (nguoi_dung_id, nghe_id, khu_vuc_id,
           kinh_nghiem_nam, chung_chi_url, giay_to_url, gioi_thieu)
         VALUES ($1, $2, $3, $4, $5, $6, $7)
         ON CONFLICT (nguoi_dung_id)
         DO UPDATE SET
           nghe_id = EXCLUDED.nghe_id,
           khu_vuc_id = EXCLUDED.khu_vuc_id,
           kinh_nghiem_nam = EXCLUDED.kinh_nghiem_nam,
           chung_chi_url = CASE WHEN $8 THEN EXCLUDED.chung_chi_url ELSE ho_so_tho.chung_chi_url END,
           giay_to_url   = CASE WHEN $9 THEN EXCLUDED.giay_to_url   ELSE ho_so_tho.giay_to_url   END,
           gioi_thieu    = CASE WHEN $10 THEN EXCLUDED.gioi_thieu   ELSE ho_so_tho.gioi_thieu    END,
           trang_thai_duyet = 'CHO_DUYET',
           ly_do_tu_choi = NULL
         RETURNING id`,
        [
          nguoiDungId,
          ngheIds[0],   // nghề đầu tiên = nghề chính
          khu_vuc_id,
          kinh_nghiem_nam,
          chungChi,
          giayTo,
          gioiThieu,
          co("chung_chi_url"),
          co("giay_to_url"),
          co("gioi_thieu"),
        ],
      );

      await luuNghe(client, hoSo.id, ngheIds);
      if (bangCap) await luuBangCap(client, hoSo.id, bangCap);
    });

    const { rows } = await pool.query(
      `${SQL_HO_SO_DAY_DU} WHERE hs.nguoi_dung_id = $1`,
      [nguoiDungId],
    );

    res.status(200).json(rows[0]);
  },
);

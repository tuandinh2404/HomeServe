import { Router } from "express";
import bcrypt from "bcryptjs";

import { giaoDich, pool } from "../db.js";
import { loi } from "../loi.js";
import { canDangNhap, taoToken, type VaiTro } from "../middleware/xacThuc.js";
import { docNgheIds, kiemTraNghe, luuNghe } from "./hoSoTho.js";

// /auth/dang-ky, /auth/dang-ky-tho, /auth/dang-nhap, /auth/toi
// Phụ trách: Tuấn. Chi tiết đường dẫn, dữ liệu, mã lỗi: xem api.md.
export const authRouter = Router();

// Độ "nặng" khi băm mật khẩu: 10 vòng mất khoảng 0,1 giây. Tăng thì an toàn hơn nhưng chậm hơn.
const VONG_BAM = 10;
const MAT_KHAU_TOI_THIEU = 6;
const EMAIL_HOP_LE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

// Hash giả để so sánh khi email không tồn tại, giúp thời gian trả lời như nhau
// → người ngoài không đo thời gian để dò email nào đã đăng ký.
const HASH_GIA = bcrypt.hashSync("khong-co-tai-khoan-nay", VONG_BAM);

function chuoi(giaTri: unknown): string {
  return typeof giaTri === "string" ? giaTri.trim() : "";
}

// Đọc + kiểm tra phần TÀI KHOẢN (email, mật khẩu, họ tên, sđt). Dùng chung cho
// đăng ký khách và đăng ký thợ, để 2 nơi luôn kiểm tra giống hệt nhau.
// Sai ô nào thì báo lỗi kèm tên ô đó ("truong") để app hiện đúng chỗ.
function docTaiKhoan(body: unknown) {
  const b = (body ?? {}) as Record<string, unknown>;
  const email = chuoi(b.email).toLowerCase();
  const matKhau = typeof b.mat_khau === "string" ? b.mat_khau : "";
  const hoTen = chuoi(b.ho_ten);
  const sdt = chuoi(b.sdt) || null;

  if (!email) throw loi.saiDuLieu("Nhập email", "email");
  if (!EMAIL_HOP_LE.test(email)) throw loi.saiDuLieu("Email không đúng định dạng", "email");
  if (matKhau.length < MAT_KHAU_TOI_THIEU) {
    throw loi.saiDuLieu(`Mật khẩu phải có ít nhất ${MAT_KHAU_TOI_THIEU} ký tự`, "mat_khau");
  }
  if (!hoTen) throw loi.saiDuLieu("Nhập họ tên", "ho_ten");
  return { email, matKhau, hoTen, sdt };
}

// POST /auth/dang-ky — công khai. Luôn tạo tài khoản KHACH (bỏ qua vai_tro app gửi lên).
// Gửi: { "email", "mat_khau", "ho_ten", "sdt" }  →  201 { "id", "email", "ho_ten", "vai_tro" }
authRouter.post("/auth/dang-ky", async (req, res) => {
  const { email, matKhau, hoTen, sdt } = docTaiKhoan(req.body);

  const hash = await bcrypt.hash(matKhau, VONG_BAM);
  try {
    const { rows } = await pool.query(
      `INSERT INTO nguoi_dung (email, mat_khau_hash, ho_ten, sdt, vai_tro)
       VALUES ($1, $2, $3, $4, 'KHACH')
       RETURNING id, email, ho_ten, vai_tro`,
      [email, hash, hoTen, sdt],
    );
    res.status(201).json(rows[0]);
  } catch (e) {
    // 23505 = trùng UNIQUE (email). Báo riêng để app hiện lỗi đúng ô email.
    if ((e as { code?: string }).code === "23505") throw loi.xungDot("Email đã được đăng ký", "email");
    throw e;
  }
});

// Thợ: số điện thoại BẮT BUỘC (khách và quản trị cần gọi). 10–11 số, bắt đầu bằng 0.
const SDT_HOP_LE = /^0\d{9,10}$/;
// Số năm kinh nghiệm tối đa chấp nhận. Muốn nới thì sửa số này.
const KINH_NGHIEM_TOI_DA = 60;

// Ảnh chứng chỉ / giấy tờ: link https (lấy từ POST /tai-len) hoặc bỏ trống.
function docUrlTuyChon(giaTri: unknown, truong: string): string | null {
  if (giaTri === undefined || giaTri === null || giaTri === "") return null;
  if (typeof giaTri !== "string") throw loi.saiDuLieu("Đường dẫn phải là chuỗi", truong);
  let url: URL;
  try {
    url = new URL(giaTri.trim());
  } catch {
    throw loi.saiDuLieu("Đường dẫn không hợp lệ", truong);
  }
  if (url.protocol !== "https:") throw loi.saiDuLieu("Đường dẫn phải bắt đầu bằng https://", truong);
  return url.href;
}

function laIdHopLe(giaTri: unknown): giaTri is number {
  return Number.isInteger(giaTri) && (giaTri as number) > 0 && (giaTri as number) <= 2147483647;
}

// POST /auth/dang-ky-tho — công khai. Thợ TỰ đăng ký: tạo tài khoản THO + hồ sơ CHO_DUYET.
// Gửi: { "email", "mat_khau", "ho_ten", "sdt",
//        "nghe_ids": [1, 3], "khu_vuc_id", "kinh_nghiem_nam", "chung_chi_url"?, "giay_to_url"? }
//   (thợ đa năng chọn nhiều nghề; app cũ gửi "nghe_id": 1 vẫn nhận)
//   → 201 { "id", "email", "ho_ten", "vai_tro": "THO",
//           "ho_so": { "id", "nghe_id", "nghe_ids", "khu_vuc_id", "kinh_nghiem_nam", "trang_thai_duyet": "CHO_DUYET" } }
// Thợ đăng nhập được ngay, nhưng CHƯA được giao việc cho tới khi quản trị duyệt
// (tìm thợ phù hợp chỉ lấy hồ sơ DA_DUYET). App gọi /auth/dang-nhap sau khi đăng ký xong.
authRouter.post("/auth/dang-ky-tho", async (req, res) => {
  const { email, matKhau, hoTen, sdt } = docTaiKhoan(req.body);
  const b = req.body as Record<string, unknown>;

  if (!sdt) throw loi.saiDuLieu("Nhập số điện thoại", "sdt");
  if (!SDT_HOP_LE.test(sdt)) throw loi.saiDuLieu("Số điện thoại gồm 10–11 số, bắt đầu bằng 0", "sdt");

  const ngheIds = docNgheIds(b);
  if (!laIdHopLe(b.khu_vuc_id)) throw loi.saiDuLieu("Chọn khu vực", "khu_vuc_id");

  // Không gửi thì coi như 0 năm
  const kinhNghiem = b.kinh_nghiem_nam ?? 0;
  if (!Number.isInteger(kinhNghiem) || (kinhNghiem as number) < 0 || (kinhNghiem as number) > KINH_NGHIEM_TOI_DA) {
    throw loi.saiDuLieu(`Số năm kinh nghiệm từ 0 đến ${KINH_NGHIEM_TOI_DA}`, "kinh_nghiem_nam");
  }
  const chungChi = docUrlTuyChon(b.chung_chi_url, "chung_chi_url");
  const giayTo = docUrlTuyChon(b.giay_to_url, "giay_to_url");

  // Nghề / khu vực phải có thật. Kiểm tra trước để báo đúng ô, thay vì để CSDL báo lỗi khóa ngoại chung chung.
  await kiemTraNghe(ngheIds);
  const { rows: coThat } = await pool.query(
    "SELECT EXISTS (SELECT 1 FROM khu_vuc WHERE id = $1) AS co_khu_vuc",
    [b.khu_vuc_id],
  );
  if (!coThat[0].co_khu_vuc) throw loi.saiDuLieu("Khu vực đã chọn không có", "khu_vuc_id");

  const hash = await bcrypt.hash(matKhau, VONG_BAM);
  try {
    // 1 transaction: tạo tài khoản và hồ sơ cùng thành công, hoặc không tạo gì cả.
    // Nhờ vậy không bao giờ có tài khoản THO mà thiếu hồ sơ.
    const ketQua = await giaoDich(async (client) => {
      const { rows: nd } = await client.query(
        `INSERT INTO nguoi_dung (email, mat_khau_hash, ho_ten, sdt, vai_tro)
         VALUES ($1, $2, $3, $4, 'THO')
         RETURNING id, email, ho_ten, vai_tro`,
        [email, hash, hoTen, sdt],
      );
      const { rows: hs } = await client.query(
        `INSERT INTO ho_so_tho (nguoi_dung_id, nghe_id, khu_vuc_id, kinh_nghiem_nam, chung_chi_url, giay_to_url)
         VALUES ($1, $2, $3, $4, $5, $6)
         RETURNING id, nghe_id, khu_vuc_id, kinh_nghiem_nam, trang_thai_duyet`,
        [nd[0].id, ngheIds[0], b.khu_vuc_id, kinhNghiem, chungChi, giayTo],
      );
      await luuNghe(client, hs[0].id, ngheIds);
      hs[0].nghe_ids = ngheIds;
      return { ...nd[0], ho_so: hs[0] };
    });
    res.status(201).json(ketQua);
  } catch (e) {
    if ((e as { code?: string }).code === "23505") throw loi.xungDot("Email đã được đăng ký", "email");
    throw e;
  }
});

// POST /auth/dang-nhap — công khai.
// Gửi: { "email", "mat_khau" }  →  200 { "token", "nguoi_dung": { "id", "ho_ten", "vai_tro" } }
authRouter.post("/auth/dang-nhap", async (req, res) => {
  const email = chuoi(req.body?.email).toLowerCase();
  const matKhau = typeof req.body?.mat_khau === "string" ? req.body.mat_khau : "";
  if (!email) throw loi.saiDuLieu("Nhập email", "email");
  if (!matKhau) throw loi.saiDuLieu("Nhập mật khẩu", "mat_khau");

  const { rows } = await pool.query(
    "SELECT id, ho_ten, vai_tro, mat_khau_hash FROM nguoi_dung WHERE email = $1",
    [email],
  );
  const nd = rows[0];
  const dung = await bcrypt.compare(matKhau, nd ? nd.mat_khau_hash : HASH_GIA);

  // Sai email hay sai mật khẩu đều cùng một câu, để không lộ email nào đã đăng ký (api.md)
  if (!nd || !dung) throw loi.chuaDangNhap("Email hoặc mật khẩu không đúng");

  const token = taoToken({ id: nd.id, vaiTro: nd.vai_tro as VaiTro });
  res.json({ token, nguoi_dung: { id: nd.id, ho_ten: nd.ho_ten, vai_tro: nd.vai_tro } });
});

// GET /auth/toi — cần đăng nhập. App gọi khi mở lên để biết token còn dùng được không.
// → 200 { "id", "email", "ho_ten", "sdt", "vai_tro" }
authRouter.get("/auth/toi", canDangNhap, async (req, res) => {
  const { rows } = await pool.query(
    "SELECT id, email, ho_ten, sdt, vai_tro FROM nguoi_dung WHERE id = $1",
    [req.nguoiDung!.id],
  );
  // Tài khoản đã bị xóa mà token còn hạn → coi như hết phiên
  if (rows.length === 0) throw loi.chuaDangNhap();
  res.json(rows[0]);
});

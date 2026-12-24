# HomeServe API — BẢN NHÁP ĐỂ THẢO LUẬN

> Trạng thái: nháp. Các mục đánh dấu **[CẦN CHỐT]** phải cả nhóm thống nhất trước khi code.
> Sau khi chốt, đặt file này ở `backend/api.md` trên nhánh `backend` (yêu cầu C.3 #10).

Base URL: `https://<ten-app>.onrender.com` (cập nhật sau khi deploy)

---

## 1. Quy ước chung

| Quy ước | Đề xuất | Ghi chú |
|---|---|---|
| Tên trường JSON (gửi lên và trả về) | `snake_case`, trùng tên cột CSDL: `ho_ten`, `gia_tran` | Backend trả thẳng `rows` của `pg`, không phải đổi tên. Android dùng `@SerializedName`, Flutter đọc trong `fromJson`. **[CẦN CHỐT]** nếu nhóm muốn `camelCase` |
| Tham số trên URL (query) | Giữ đúng như đề: `?trangThai=&khuVuc=`, `?tu=&den=` | Để giảng viên đối chiếu với đề dễ dàng |
| Xác thực | Header `Authorization: Bearer <token>` | Token hết hạn sau 7 ngày. App nhận 401 thì đăng xuất và về màn đăng nhập |
| **Định dạng trả về** | Thành công: `{ "status": 200, "data": <dữ liệu> }` | `status` luôn bằng mã HTTP. `phanHoi.ts` tự bọc, route chỉ viết `res.json(duLieu)` |
| **Định dạng lỗi** | `{ "status": 400, "loi": "Thông báo cho người dùng", "truong": "email" }` | `truong` chỉ có khi lỗi thuộc về một ô nhập, để app báo lỗi đúng ô |
| Tiền | Số nguyên, đơn vị VND: `150000` | Không dùng số thập phân |
| Ngày giờ | Chuỗi ISO 8601 có múi giờ: `2026-11-02T14:00:00+07:00` | |
| Danh sách dài | `?trang=1&soLuong=20` (mặc định 1 và 20) | Chỉ áp dụng cho danh sách có thể dài: yêu cầu, đánh giá |

### Mã trạng thái HTTP

| Mã | Khi nào |
|---|---|
| 200 | Thành công (GET, PATCH, DELETE) |
| 201 | Tạo mới thành công (POST) |
| 400 | Dữ liệu gửi lên thiếu hoặc sai |
| 401 | Thiếu token, token sai hoặc hết hạn, sai mật khẩu |
| 403 | Có token nhưng sai vai trò, hoặc không phải chủ của dữ liệu |
| 404 | Không tìm thấy |
| 409 | Xung đột: email đã tồn tại, xóa thứ đang được dùng, chuyển trạng thái không hợp lệ |
| 500 | Lỗi máy chủ |

### Giá trị cố định (viết y hệt ở backend, Android, Flutter)

| Trường | Giá trị |
|---|---|
| `nguoi_dung.vai_tro` | `KHACH`, `THO`, `QUAN_TRI` |
| `ho_so_tho.trang_thai_duyet` | `CHO_DUYET`, `DA_DUYET`, `TU_CHOI` |
| `yeu_cau.trang_thai` | `CHO_NHAN`, `DA_NHAN`, `DANG_LAM`, `HOAN_TAT`, `HUY` |
| `phan_cong.trang_thai` | `CHO_THO_NHAN`, `DA_NHAN`, `TU_CHOI` |
| `khieu_nai.trang_thai` | `MOI`, `DANG_XU_LY`, `DA_XU_LY` |

**[CẦN CHỐT]** Theo đề, đơn có các trạng thái *chờ nhận → đã nhận → đang làm → hoàn tất → hủy*. Nhưng "chờ nhận" đang gộp hai tình huống: quản trị chưa phân công thợ, và đã phân công nhưng thợ chưa bấm nhận. Nếu bàn phân việc cần lọc riêng những yêu cầu chưa ai được gán, có thể thêm trạng thái `CHO_PHAN_CONG`.

**Chuyển trạng thái hợp lệ** (máy chủ kiểm tra; sai thứ tự thì trả 409):
`CHO_NHAN → DA_NHAN → DANG_LAM → HOAN_TAT`. Được chuyển sang `HUY` khi đơn chưa ở `DANG_LAM`.

---

## 2. API của luồng đầu tiên (cho mốc tuần 11) — viết chi tiết

> Các ví dụ "trả về" bên dưới là **phần nằm trong `data`**. Server thật gửi `{ "status": 200, "data": <ví dụ> }`. Ví dụ lỗi thì thêm `"status"` cạnh `"loi"`.

### GET /health
Quyền: công khai · Phụ trách: A
```json
200 { "ok": true }
```

### POST /auth/dang-ky
Quyền: công khai · Phụ trách: A
```json
// Gửi lên
{ "email": "khach1@gmail.com", "mat_khau": "123456", "ho_ten": "Nguyễn Văn A", "sdt": "0901234567" }
// 201
{ "id": 7, "email": "khach1@gmail.com", "ho_ten": "Nguyễn Văn A", "vai_tro": "KHACH" }
```
Lỗi: 400 khi thiếu email hoặc mật khẩu, email sai định dạng, mật khẩu dưới 6 ký tự · 409 khi email đã tồn tại.
Tài khoản đăng ký qua API này **luôn có vai trò `KHACH`**. Máy chủ bỏ qua `vai_tro` nếu app gửi lên.

**Đã chốt:** thợ **tự đăng ký** bằng API riêng `POST /auth/dang-ky-tho` bên dưới (phương án sát đề vì có bước "duyệt hồ sơ thợ"). Thợ chưa duyệt **vẫn đăng nhập được** nhưng **chưa được giao việc**.

### POST /auth/dang-ky-tho
Quyền: công khai · Phụ trách: Tuấn
```json
// Gửi lên
{ "email": "tho.moi@gmail.com", "mat_khau": "123456", "ho_ten": "Trần Văn Thợ", "sdt": "0901234567",
  "nghe_ids": [1, 3], "khu_vuc_id": 3, "kinh_nghiem_nam": 5,
  "chung_chi_url": "https://...", "giay_to_url": "https://..." }
// 201 (phần trong "data")
{ "id": 31, "email": "tho.moi@gmail.com", "ho_ten": "Trần Văn Thợ", "vai_tro": "THO",
  "ho_so": { "id": 28, "nghe_id": 1, "nghe_ids": [1, 3], "khu_vuc_id": 3, "kinh_nghiem_nam": 5, "trang_thai_duyet": "CHO_DUYET" } }
```
- Tạo **tài khoản `THO` + hồ sơ `CHO_DUYET` trong 1 transaction**: lỗi ở bước nào thì không tạo gì cả.
- `sdt` **bắt buộc** (10–11 số, bắt đầu bằng 0). `nghe_ids` = mảng id danh mục (`GET /danh-muc-dv`), thợ đa năng chọn nhiều nghề, nghề đầu tiên là nghề chính (`nghe_id`); app cũ gửi `"nghe_id": 1` vẫn nhận, `khu_vuc_id` = id khu vực. `kinh_nghiem_nam` 0–60, không gửi thì là 0.
- `chung_chi_url`, `giay_to_url` không bắt buộc, phải là link `https` (tải ảnh lên bằng `POST /tai-len` trước).
- Máy chủ bỏ qua `vai_tro` app gửi lên. Đăng ký xong, app gọi `POST /auth/dang-nhap` để lấy token.
- Thợ chưa duyệt: `GET /yeu-cau/:id/tho-phu-hop` không trả thợ này cho tới khi quản trị duyệt bằng `PATCH /ho-so-tho/:id/duyet`.

Lỗi (luôn có `truong`): 400 thiếu / sai `email`, `mat_khau`, `ho_ten`, `sdt`, `nghe_id`, `khu_vuc_id`, `kinh_nghiem_nam`, `chung_chi_url`, `giay_to_url`; nghề hoặc khu vực không có → 400 đúng ô đó · 409 `email` khi email đã được đăng ký.

### POST /auth/dang-nhap
Quyền: công khai · Phụ trách: A
```json
// Gửi lên
{ "email": "khach1@gmail.com", "mat_khau": "123456" }
// 200
{ "token": "eyJhbGciOi...", "nguoi_dung": { "id": 7, "ho_ten": "Nguyễn Văn A", "vai_tro": "KHACH" } }
```
Lỗi: 400 khi thiếu trường · 401 với thông báo `"Email hoặc mật khẩu không đúng"`. Dùng cùng một thông báo cho cả hai trường hợp sai email và sai mật khẩu, để người ngoài không dò được email nào đã đăng ký.

### GET /auth/toi
Quyền: đã đăng nhập · Phụ trách: A
Hai app gọi API này khi mở lên để kiểm tra token còn hạn không.
```json
200 { "id": 7, "email": "khach1@gmail.com", "ho_ten": "Nguyễn Văn A", "sdt": "0901234567", "vai_tro": "KHACH" }
```
Lỗi: 401.

### GET /danh-muc-dv
Quyền: công khai · Phụ trách: C
```json
200 [ { "id": 1, "ten": "Điện", "so_dich_vu": 8 }, { "id": 2, "ten": "Nước", "so_dich_vu": 7 } ]
```

### GET /dich-vu?danhMucId=1
Quyền: công khai · Phụ trách: C
```json
200 [ { "id": 12, "danh_muc_id": 1, "ten": "Thay ổ cắm", "gia_san": 80000, "gia_tran": 150000, "don_vi": "cái", "anh_url": null } ]
```
`anh_url`: ảnh riêng quản trị tải lên; `null` thì app dùng ảnh có sẵn của danh mục.
Lỗi: 400 khi `danhMucId` không phải số. Không truyền `danhMucId` thì trả tất cả dịch vụ.

### GET /dich-vu/:id/bang-gia
Quyền: công khai · Phụ trách: C
```json
200 { "id": 12, "ten": "Thay ổ cắm", "mo_ta": "Gồm tháo ổ cũ, lắp ổ mới", "gia_san": 80000, "gia_tran": 150000, "don_vi": "cái", "anh_url": null, "danh_muc": { "id": 1, "ten": "Điện" } }
```
Lỗi: 404.

**[CẦN CHỐT]** Bảng giá ở mức **dịch vụ** (mỗi dịch vụ một cặp giá sàn và giá trần, như bảng `dich_vu` đề gợi ý), hay ở mức **hạng mục nhỏ hơn**? Câu trả lời quyết định cách `bao_gia_chi_tiet` so với giá trần ở mục 3.

### Quản lý danh mục và dịch vụ (chỉ `QUAN_TRI`)
Phụ trách: B

| Phương thức | Đường dẫn | Gửi lên | Thành công | Lỗi riêng |
|---|---|---|---|---|
| POST | /danh-muc-dv | `{ "ten" }` | 201 + bản ghi | 409 khi trùng tên |
| PATCH | /danh-muc-dv/:id | `{ "ten" }` | 200 + bản ghi | 404, 409 |
| DELETE | /danh-muc-dv/:id | | 200 | 409 khi danh mục còn dịch vụ |
| POST | /dich-vu | `{ "danh_muc_id", "ten", "mo_ta", "gia_san", "gia_tran", "don_vi", "anh_url"? }` | 201 + bản ghi | 400 khi `gia_san` ≤ 0 hoặc `gia_tran` < `gia_san` |
| PATCH | /dich-vu/:id | các trường cần sửa (`"anh_url": null` = bỏ ảnh riêng) | 200 + bản ghi | 400 (link ảnh phải `https`), 404 |
| DELETE | /dich-vu/:id | | 200 | 409 khi đã có yêu cầu dùng dịch vụ này |

Mọi đường dẫn trong bảng trên: không có token thì trả **401**; có token nhưng vai trò `KHACH` hoặc `THO` thì trả **403**. Đây là mục giảng viên sẽ thử bằng Postman.

---

### Báo cáo (chỉ `QUAN_TRI`) — Phụ trách: Tuấn

Chung cho 3 báo cáo:
- `?tu=YYYY-MM-DD&den=YYYY-MM-DD` tính theo **giờ Việt Nam**, lấy **trọn ngày `den`**. Không gửi `den` = hôm nay; không gửi `tu` = 30 ngày gần nhất. Tối đa 366 ngày. Sai dạng / `tu` sau `den` → 400 kèm `truong`.
- `?soLuong=` (1–50, mặc định 10) cho danh sách top.
- Kết quả luôn có `tu`, `den` đã dùng, để app hiện lại khoảng ngày.

**GET /bao-cao/dich-vu-pho-bien** — dịch vụ được đặt nhiều nhất (đếm yêu cầu tạo trong khoảng ngày):
```json
{ "tu": "2026-11-07", "den": "2026-12-06", "tong_yeu_cau": 29,
  "du_lieu": [ { "dich_vu_id": 17, "ten_dich_vu": "Nạp gas R410A", "ten_danh_muc": "Máy lạnh",
                 "so_yeu_cau": 2, "so_hoan_tat": 1, "so_huy": 1 } ] }
```
`tong_yeu_cau` là tổng của MỌI dịch vụ (không chỉ top), để app tính phần trăm.

**GET /bao-cao/thoi-gian-phan-hoi** — đơn vị **phút**, làm tròn 1 số lẻ. Hai chặng:
quản trị = từ lúc khách tạo yêu cầu → lần phân công đầu tiên; thợ = từ lúc được phân công → lúc trả lời nhận / từ chối.
```json
{ "tu": "2026-11-01", "den": "2026-11-30",
  "tong_quan": { "so_yeu_cau_da_phan_cong": 80, "tb_phut_phan_cong": 60, "so_yeu_cau_chua_phan_cong": 20,
                 "so_luot_tho_tra_loi": 80, "tb_phut_tho_tra_loi": 60, "so_luot_tho_chua_tra_loi": 0 },
  "theo_ngay": [ { "ngay": "2026-11-01", "so_yeu_cau_da_phan_cong": 1, "tb_phut_phan_cong": 60,
                   "so_luot_tho_tra_loi": 1, "tb_phut_tho_tra_loi": 60 } ] }
```
`theo_ngay` có **đủ mọi ngày** trong khoảng (ngày không có dữ liệu: số = 0, trung bình = `null`) để vẽ biểu đồ đường liền mạch.

**GET /bao-cao/tho-bi-khieu-nai** — thợ bị khiếu nại nhiều (khiếu nại gửi trong khoảng ngày, tính cho thợ đã nhận làm yêu cầu đó):
```json
{ "tu": "...", "den": "...", "tong_khieu_nai": 5,
  "du_lieu": [ { "tho_id": 2, "ho_ten": "Thợ mẫu 1", "sdt": null, "ten_nghe": "Điện", "diem_tb": 4,
                 "so_khieu_nai": 3, "so_chua_xu_ly": 2, "so_gia_vuot_tran": 1, "so_chat_luong": 1,
                 "so_thai_do": 1, "so_khac": 0 } ] }
```

### Công nợ hoa hồng (chỉ `QUAN_TRI`) — Phụ trách: Tuấn

Cách tính (VND, số nguyên): `hoa_hong_phat_sinh` = tổng `hoa_hong_san` của các yêu cầu thợ **đã nhận làm** và khách đã thanh toán · `da_nop` = tổng các lần thợ nộp · `con_no` = phát sinh − đã nộp.

**GET /cong-no** (`?conNo=true` = chỉ thợ còn nợ) — mọi thợ, còn nợ nhiều nhất lên đầu:
```json
{ "tong_con_no": 140000,
  "du_lieu": [ { "tho_id": 2, "ho_ten": "Thợ mẫu 1", "sdt": null, "so_don_da_thanh_toan": 3,
                 "tong_doanh_thu": 1000000, "hoa_hong_phat_sinh": 100000, "da_nop": 0, "con_no": 100000 } ] }
```

**GET /tho/:id/cong-no** — 1 thợ: các số như trên + 50 lần thanh toán và 50 lần nộp gần nhất:
```json
{ "tho_id": 2, "ho_ten": "...", "hoa_hong_phat_sinh": 100000, "da_nop": 30000, "con_no": 70000, "...": "...",
  "thanh_toan":  [ { "yeu_cau_id": 26, "ten_dich_vu": "...", "tong_tien": 500000, "ti_le_hoa_hong": 0.1,
                     "hoa_hong_san": 50000, "hinh_thuc": "TIEN_MAT", "thoi_diem": "..." } ],
  "lich_su_nop": [ { "id": 1, "so_tien": 30000, "ngay_nop": "...", "ghi_chu": "Tiền mặt đợt 1",
                     "nguoi_ghi": "Quản trị HomeServe" } ] }
```
Lỗi: 400 `id` không phải số · 404 không có thợ này (kể cả id của khách / quản trị).

**POST /tho/:id/nop-hoa-hong** — quản trị ghi nhận thợ đã nộp tiền:
```json
// Gửi lên
{ "so_tien": 30000, "ghi_chu": "Tiền mặt đợt 1" }
// 201
{ "nop": { "id": 1, "tho_id": 2, "so_tien": 30000, "ngay_nop": "...", "ghi_chu": "...", "ghi_boi": 27 },
  "cong_no": { "hoa_hong_phat_sinh": 100000, "da_nop": 30000, "con_no": 70000 } }
```
- `so_tien`: số nguyên dương, tối đa 100.000.000 / lần. `ghi_chu` không bắt buộc.
- **Không cho nộp quá số còn nợ** → 409 `so_tien` "Số tiền lớn hơn công nợ còn lại (70.000 đ)". Chạy trong transaction và khóa dòng của thợ, nên 2 quản trị bấm cùng lúc cũng không nộp vượt.
- `ghi_boi` lấy từ token của quản trị, không lấy từ app.

### Đánh giá — Phụ trách: Tâm

**POST /danh-gia** (`KHACH` hoặc `THO`) — đánh giá hai chiều sau khi yêu cầu `HOAN_TAT`:
```json
// Gửi lên
{ "yeu_cau_id": 61, "so_sao": 5, "noi_dung": "Thợ làm nhanh" }
// 201
{ "id": 81, "yeu_cau_id": 61, "nguoi_danh_gia_id": 4, "nguoi_duoc_danh_gia_id": 2,
  "so_sao": 5, "noi_dung": "Thợ làm nhanh", "tao_luc": "2026-12-20T05:00:00.000Z" }
```
- **Người được đánh giá do server tự tìm**, app không gửi: khách → thợ đã nhận đơn; thợ → khách chủ đơn.
- `so_sao`: số nguyên 1–5. `noi_dung`: không bắt buộc, tối đa 1000 ký tự (cắt khoảng trắng 2 đầu).
- Khách chấm thợ → tính lại `ho_so_tho.diem_tb` = trung bình số sao thợ nhận được, **cùng transaction** với lệnh thêm đánh giá.
- Lỗi: 400 sai `yeu_cau_id` / `so_sao` / `noi_dung` (kèm `truong`) · 401 chưa đăng nhập · 403 quản trị, hoặc không phải chủ đơn / thợ của đơn · 404 không có yêu cầu · 409 yêu cầu chưa `HOAN_TAT` · 409 đã đánh giá yêu cầu này rồi (mỗi người 1 lần / yêu cầu).

### Khiếu nại — Phụ trách: Tâm

**POST /khieu-nai** (`KHACH`, chủ đơn) — đơn phải **đã có thợ nhận** (khiếu nại là về thợ):
```json
// Gửi lên
{ "yeu_cau_id": 61, "loai": "GIA_VUOT_TRAN", "noi_dung": "Thợ tính cao hơn giá niêm yết" }
// 201
{ "id": 15, "yeu_cau_id": 61, "khach_id": 4, "loai": "GIA_VUOT_TRAN", "noi_dung": "...",
  "trang_thai": "MOI", "quyet_dinh": null, "xu_ly_boi": null, "tao_luc": "...", "xu_ly_luc": null }
```
- `loai` ∈ `GIA_VUOT_TRAN`, `CHAT_LUONG`, `THAI_DO`, `KHAC`. `noi_dung` bắt buộc, tối đa 2000 ký tự.
- Lỗi: 400 sai dữ liệu (kèm `truong`) · 403 không phải chủ đơn / không phải khách · 404 không có yêu cầu · 409 đơn chưa có thợ nhận.

**GET /khieu-nai?trangThai=** (`QUAN_TRI`) — mới nhất lên đầu; không gửi `trangThai` = tất cả:
```json
[ { "id": 15, "yeu_cau_id": 61, "khach_id": 4, "loai": "CHAT_LUONG", "noi_dung": "...", "trang_thai": "MOI",
    "quyet_dinh": null, "xu_ly_boi": null, "tao_luc": "...", "xu_ly_luc": null,
    "ten_khach": "Nguyễn Thị Khách", "ten_dich_vu": "Lắp đèn trần", "tho_id": 2, "ten_tho": "Trần Văn Điện" } ]
```
Lỗi: 400 `trangThai` không thuộc `MOI`, `DANG_XU_LY`, `DA_XU_LY`.

**PATCH /khieu-nai/:id/quyet-dinh** (`QUAN_TRI`) — nhận xử lý hoặc chốt kết quả, trả về dòng khiếu nại đã sửa:
```json
{ "trang_thai": "DANG_XU_LY" }
{ "trang_thai": "DA_XU_LY", "quyet_dinh": "Hoàn lại phần vượt trần cho khách" }
```
- `trang_thai` ∈ `DANG_XU_LY`, `DA_XU_LY`. Chốt `DA_XU_LY` thì **bắt buộc** có `quyet_dinh`.
- `xu_ly_boi` (lấy từ token) và `xu_ly_luc = now()` do server tự ghi.
- Lỗi: 400 sai dữ liệu (kèm `truong`) · 404 không có khiếu nại · 409 khiếu nại đã `DA_XU_LY` (không sửa nữa). Có khóa dòng trong transaction, 2 quản trị bấm cùng lúc thì người sau nhận 409.

### Thợ đa năng, hồ sơ chi tiết, báo giá chi tiết (nâng cấp 24/12) — Phụ trách: Tuấn
Cần chạy `sql/nang-cap-2412.sql` trên CSDL trước khi deploy bản này.

**GET /tho/ho-so** (THO) — hồ sơ của chính mình, để mở màn sửa hồ sơ:
```json
200 { "id": 1, "nghe_id": 1, "ten_nghe": "Điện, Máy lạnh", "nghe": [ { "id": 1, "ten": "Điện" }, { "id": 3, "ten": "Máy lạnh" } ],
      "kinh_nghiem_nam": 5, "gioi_thieu": "...", "giay_to_url": "https://...", "khu_vuc_id": 1, "ten_khu_vuc": "Quận 1",
      "bang_cap": [ { "id": 1, "loai": "BANG_CAP", "ten": "Trung cấp Điện", "noi_cap": "...", "nam_cap": 2017, "anh_url": null } ],
      "trang_thai_duyet": "DA_DUYET", "ly_do_tu_choi": null, "diem_tb": "4.8", "so_viec": 32 }
```
Lỗi: 404 khi chưa có hồ sơ. `GET /ho-so-tho` (quản trị) trả cùng dạng này.

**POST /tho/ho-so** (THO) — gửi / sửa hồ sơ, hồ sơ về `CHO_DUYET`:
```json
{ "nghe_ids": [1, 3], "khu_vuc_id": 1, "kinh_nghiem_nam": 5, "gioi_thieu": "...", "giay_to_url": "https://...",
  "bang_cap": [ { "loai": "BANG_CAP", "ten": "...", "noi_cap": "...", "nam_cap": 2017, "anh_url": "https://..." } ] }
```
- `loai` bằng cấp: `BANG_CAP` · `CHUNG_CHI` · `GIAY_PHEP`. `noi_cap`, `nam_cap`, `anh_url` không bắt buộc.
- Trường nào **không gửi** thì giữ nguyên (`gioi_thieu`, `giay_to_url`, `chung_chi_url`, `bang_cap`). Gửi `bang_cap` là **thay cả danh sách**.
- Tối đa 10 nghề, 10 bằng cấp; giới thiệu tối đa 500 ký tự; năm cấp 1950 → năm nay; ảnh phải là link `https` (từ `POST /tai-len`).
- Trả 200 + hồ sơ đầy đủ như `GET /tho/ho-so`.

**Tìm thợ phù hợp** (`GET /yeu-cau/:id/tho-phu-hop`): thợ có **ít nhất 1 nghề** khớp danh mục của dịch vụ. Mỗi thợ có thêm `ten_nghe`.

**GET /yeu-cau/:id** thêm `ho_so_tho` (thợ được gán, `null` nếu chưa gán): `{ "nghe": [...], "kinh_nghiem_nam", "gioi_thieu", "bang_cap": [...] }`. **Không có giấy tờ tùy thân.** Mỗi dòng `bao_gia[]` thêm `loai`, `don_vi`, `ghi_chu`.

**Báo giá chi tiết** (THO):

| Phương thức | Đường dẫn | Gửi lên | Thành công | Lỗi riêng |
|---|---|---|---|---|
| POST | /bao-gia-chi-tiet | `{ "yeu_cau_id", "dich_vu_id", "hang_muc", "so_luong", "don_gia", "loai"?, "don_vi"?, "ghi_chu"? }` | 201 + dòng | 400, 404, 409 |
| PATCH | /bao-gia-chi-tiet/:id | `{ "hang_muc", "so_luong", "don_gia", "loai"?, "don_vi"?, "ghi_chu"? }` (gửi đủ dòng) | 200 + dòng, tính lại `vuot_tran` | 404 không phải dòng của mình; 409 đơn không còn `DANG_LAM` hoặc quản trị đã xem xét dòng |
| DELETE | /bao-gia-chi-tiet/:id | | 200 | như PATCH |

`loai` dòng: `VAT_TU` (vật tư) · `CONG_THO` (công thợ, mặc định) · `PHI_KHAC`. `don_vi` tối đa 20 ký tự (trống thì app hiện đơn vị của dịch vụ), `ghi_chu` tối đa 300.

## 3. Các API còn lại — chỉ liệt kê, viết chi tiết khi tới lượt làm

| Phương thức + đường dẫn | Quyền | Việc | Phụ trách |
|---|---|---|---|
| GET, POST /tho/ho-so | THO | ✅ Đã làm, xem mục "nâng cấp 24/12" ở trên | Tuấn |
| GET /ho-so-tho?trangThai=CHO_DUYET | QUAN_TRI | Danh sách hồ sơ chờ duyệt | B |
| PATCH /ho-so-tho/:id/duyet | QUAN_TRI | Duyệt hoặc từ chối hồ sơ | B |
| POST /tai-len | đã đăng nhập | Tải ảnh hoặc video ngắn lên Supabase Storage, trả về URL. Máy chủ giới hạn loại tệp và dung lượng | C |
| POST /yeu-cau | KHACH | Tạo yêu cầu: dịch vụ, mô tả, ảnh/video, địa chỉ, khu vực, tọa độ, thời gian mong muốn | C |
| GET /yeu-cau/cua-toi | KHACH | Danh sách đơn của khách | D |
| GET /yeu-cau/:id | chủ đơn, thợ được gán, QUAN_TRI | Chi tiết đơn; thợ được gán (tên, ảnh, số sao, số việc đã làm); thời gian thợ dự kiến tới; `bao_gia[]` gồm hạng mục, số lượng, đơn giá, thành tiền và cờ `vuot_tran` | D |
| PATCH /yeu-cau/:id/huy | KHACH (chủ đơn) | Hủy đơn khi chưa ở `DANG_LAM` | D |
| GET /yeu-cau?trangThai=&khuVuc=&trang=&soLuong= | QUAN_TRI | Bàn phân việc; trả `{ du_lieu, tong }`, mỗi yêu cầu có dịch vụ, khu vực, tên khách, địa chỉ, lịch hẹn, trạng thái và thời điểm tạo | B |
| GET /yeu-cau/:id/tho-phu-hop | QUAN_TRI | **Điểm nhấn ②**: thợ đúng nghề, đúng khu vực, sắp theo số sao | B |
| PATCH /yeu-cau/:id/phan-cong | QUAN_TRI | Gán thợ cho yêu cầu (dùng transaction) | B |
| GET /tho/toi/viec | THO | Việc được giao cho thợ | A |
| PATCH /phan-cong/:id/nhan | THO | Thợ nhận việc (kèm thời gian dự kiến tới) hoặc từ chối | A |
| PATCH /yeu-cau/:id/trang-thai | THO | Chuyển sang `DANG_LAM` | A |
| POST /bao-gia-chi-tiet | THO | **Điểm nhấn ①**: thêm các dòng báo giá; máy chủ so từng dòng với `gia_tran` và đánh dấu dòng vượt trần | A |
| GET /bao-gia-chi-tiet?vuotTran=true&daXemXet=false | QUAN_TRI | Danh sách báo giá vượt trần cần xem lại | B |
| PATCH /bao-gia-chi-tiet/:id/xem-xet | QUAN_TRI | Quản trị đánh dấu đã xem xét | B |
| POST /thanh-toan | KHACH | Xác nhận hoàn tất và thanh toán; tính hoa hồng; chuyển đơn sang `HOAN_TAT` (dùng transaction) | D |
| POST /danh-gia | KHACH, THO | ✅ Đã làm, xem mục "Đánh giá" ở trên | Tâm |
| POST /khieu-nai | KHACH | ✅ Đã làm, xem mục "Khiếu nại" ở trên | Tâm |
| GET /khieu-nai?trangThai= | QUAN_TRI | ✅ Đã làm, xem mục "Khiếu nại" ở trên | Tâm |
| PATCH /khieu-nai/:id/quyet-dinh | QUAN_TRI | ✅ Đã làm, xem mục "Khiếu nại" ở trên | Tâm |
| GET /tho/:id/cong-no | QUAN_TRI | ✅ Đã làm, kèm `GET /cong-no` và `POST /tho/:id/nop-hoa-hong`: xem mục "Công nợ hoa hồng" ở trên | Tuấn |
| GET /bao-cao/dich-vu-pho-bien?tu=&den= | QUAN_TRI | ✅ Đã làm, xem mục "Báo cáo" ở trên | Tuấn |
| GET /bao-cao/thoi-gian-phan-hoi?tu=&den= | QUAN_TRI | ✅ Đã làm, xem mục "Báo cáo" ở trên | Tuấn |
| GET /bao-cao/tho-bi-khieu-nai?tu=&den= | QUAN_TRI | ✅ Đã làm, xem mục "Báo cáo" ở trên | Tuấn |

**[CẦN CHỐT]** để làm được điểm nhấn ①:
- Mỗi dòng `bao_gia_chi_tiet` phải liên kết tới dịch vụ hoặc hạng mục nào để máy chủ biết so với `gia_tran` nào? Bảng đề gợi ý chỉ có cột chữ `hang_muc`.
- Lưu dấu "vượt trần" và "đã xem xét" ở đâu?

**[CẦN CHỐT]** Bảng đề gợi ý thiếu một số cột mà chức năng bắt buộc cần:
- `yeu_cau` chưa có cột **khu vực**, trong khi bàn phân việc phải lọc `?khuVuc=` và tìm thợ cùng khu vực. Chỉ có tọa độ thì khó so với `ho_so_tho.khu_vuc`.
- Chưa có chỗ lưu **thời gian thợ dự kiến tới**, mà app Client phải hiển thị.
- `nguoi_dung` chưa có **ảnh đại diện**, mà app Client phải hiện ảnh thợ.
- Chưa rõ **tỉ lệ hoa hồng** lấy từ đâu (một con số chung, hay riêng cho từng dịch vụ hoặc từng thợ).

---

## 4. Câu hỏi cần thảo luận (tổng hợp)

1. JSON dùng `snake_case` hay `camelCase`?
2. Có thêm trạng thái `CHO_PHAN_CONG` không?
3. Thợ tạo tài khoản theo phương án (a) hay (b)?
4. Bảng giá ở mức dịch vụ hay mức hạng mục?
5. Báo giá liên kết với giá trần thế nào, và lưu dấu vượt trần ở đâu?
6. Thợ dùng app Android (vai trò thứ hai của App Admin) đúng không?
7. Thêm các cột còn thiếu: khu vực của yêu cầu, thời gian dự kiến tới, ảnh đại diện, tỉ lệ hoa hồng.

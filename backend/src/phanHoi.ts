import type { RequestHandler } from "express";

// Mọi phản hồi JSON đều có "status" = mã HTTP, để app đọc được ngay trong dữ liệu.
//   Thành công:  { "status": 200, "data": <dữ liệu route trả về> }
//   Lỗi:         { "status": 404, "loi": "Không tìm thấy ...", "truong": "email" }
// Route KHÔNG phải sửa gì: vẫn viết res.json(duLieu) hoặc throw loi.xxx(...) như cũ,
// hàm này tự bọc lại ngay trước khi gửi đi.
// Phải gắn ĐẦU TIÊN trong app.ts, để cả lỗi "JSON hỏng" (express.json báo) cũng được bọc.
// Muốn đổi tên khóa (ví dụ "data" → "du_lieu") thì chỉ sửa trong hàm này.
export const ganTrangThai: RequestHandler = (_req, res, next) => {
  const guiJsonGoc = res.json.bind(res);

  res.json = (noiDung?: unknown) => {
    const status = res.statusCode;
    // Lỗi: giữ nguyên "loi", "truong" ở ngoài cùng (app đang đọc 2 khóa này), thêm "status"
    if (status >= 400) {
      return guiJsonGoc({ status, ...(noiDung as Record<string, unknown>) });
    }
    // Thành công: dữ liệu (object, mảng...) nằm trong "data"
    return guiJsonGoc({ status, data: noiDung ?? null });
  };

  next();
};

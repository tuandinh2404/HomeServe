package com.ctrlcctrlv.homeserve.common;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

// Hộp hỏi lại trước khi làm việc không hoàn tác được: xóa, từ chối, duyệt, gán thợ.
// Chỉ gọi API trong khiDongY, tức là SAU khi người dùng bấm nút đồng ý.
//
//   XacNhanDialog.hoiXoa(requireContext(), "danh mục Điện", () -> goiApiXoa(danhMuc));
//       → "Xóa danh mục Điện?"   [Hủy] [Xóa]
//
//   XacNhanDialog.hoi(requireContext(), "Giao việc cho Nguyễn Văn B?", null, "Giao việc",
//           () -> goiApiPhanCong(tho));
//       → "Giao việc cho Nguyễn Văn B?"   [Hủy] [Giao việc]
public final class XacNhanDialog {

    private XacNhanDialog() { }

    public static void hoi(Context context, String tieuDe, @Nullable String noiDung,
                           String nutDongY, Runnable khiDongY) {
        MaterialAlertDialogBuilder hop = new MaterialAlertDialogBuilder(context)
                .setTitle(tieuDe)
                .setNegativeButton("Hủy", (d, i) -> d.dismiss())
                .setPositiveButton(nutDongY, (d, i) -> khiDongY.run());
        if (noiDung != null) hop.setMessage(noiDung);
        hop.show();
    }

    // Hộp có 1 ô nhập chữ BẮT BUỘC (lý do từ chối hồ sơ, quyết định xử lý khiếu nại).
    // Ô trống thì báo lỗi ngay ô đó và giữ hộp mở; có chữ mới gọi khiDongY(chữ đã cắt khoảng trắng).
    public interface KhiNhap { void nhan(String chu); }

    public static void nhapChu(Context context, String tieuDe, String goiY, String nutDongY, KhiNhap khiDongY) {
        TextInputLayout khung = new TextInputLayout(context);
        TextInputEditText o = new TextInputEditText(khung.getContext());
        o.setMinLines(2);
        khung.setHint(goiY);
        khung.addView(o);
        int le = Math.round(20 * context.getResources().getDisplayMetrics().density);
        khung.setPadding(le, le / 2, le, 0);

        AlertDialog hop = new MaterialAlertDialogBuilder(context)
                .setTitle(tieuDe)
                .setView(khung)
                .setNegativeButton("Hủy", null)
                .setPositiveButton(nutDongY, null)   // gắn xử lý ở dưới để hộp không tự đóng khi ô trống
                .show();
        hop.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String chu = o.getText() == null ? "" : o.getText().toString().trim();
            if (chu.isEmpty()) {
                khung.setError("Không được để trống");
                return;
            }
            hop.dismiss();
            khiDongY.nhan(chu);
        });
    }

    // Mẫu riêng cho xóa, vì xóa là việc hay gặp nhất (yêu cầu bắt buộc của môn)
    public static void hoiXoa(Context context, String tenThuCanXoa, Runnable khiDongY) {
        hoi(context, "Xóa " + tenThuCanXoa + "?", "Không thể hoàn tác sau khi xóa.", "Xóa", khiDongY);
    }
}

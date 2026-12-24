package com.ctrlcctrlv.homeserve.common;

import android.content.res.ColorStateList;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import com.ctrlcctrlv.homeserve.R;

import java.util.Locale;

// Các mảnh "phiếu sửa chữa" dùng chung cho thẻ đơn, giống app khách (Flutter):
//   Phieu.so(124)                        → "Số 000124"
//   Phieu.nhan(tvTrangThai, "DANG_LAM")  → nhãn "Đang làm", chữ + chấm hổ phách, nền hổ phách nhạt
//   Phieu.conDau(tvDau, "HOAN_TAT")      → hiện con dấu tròn "HOÀN TẤT"; đơn còn chạy thì ẩn
// Màu theo trạng thái: chờ = xám, đã nhận = xanh mực, đang làm = hổ phách, xong = xanh lá, hủy = đỏ.
public final class Phieu {

    private Phieu() { }

    public static String so(int id) {
        return String.format(Locale.US, "Số %06d", id);
    }

    // "12 Lê Lợi" + "Quận 1" → "12 Lê Lợi, Quận 1"; địa chỉ đã có "Quận 1" thì không ghi lần nữa
    public static String diaChi(String diaChi, String khuVuc) {
        String d = diaChi == null ? "" : diaChi.trim();
        if (khuVuc == null || khuVuc.isEmpty() || d.toLowerCase(Locale.ROOT).contains(khuVuc.toLowerCase(Locale.ROOT))) return d;
        return d.isEmpty() ? khuVuc : d + ", " + khuVuc;
    }

    public static void nhan(TextView tv, String ma) {
        nhan(tv, HangSo.tenHienThi(ma), ma);
    }

    // Chữ tự đặt (vd "Chờ bạn trả lời") nhưng màu vẫn theo mã trạng thái
    public static void nhan(TextView tv, String chu, String ma) {
        int[] m = mau(ma);
        int chuMau = ContextCompat.getColor(tv.getContext(), m[0]);
        tv.setText(chu);
        tv.setTextColor(chuMau);
        tv.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(tv.getContext(), m[1])));
        TextViewCompat.setCompoundDrawableTintList(tv, ColorStateList.valueOf(chuMau));
    }

    public static void conDau(TextView tv, String ma) {
        boolean xong = HangSo.TrangThaiYeuCau.HOAN_TAT.equals(ma);
        boolean huy = HangSo.TrangThaiYeuCau.HUY.equals(ma);
        tv.setVisibility(xong || huy ? View.VISIBLE : View.GONE);
        if (!xong && !huy) return;
        int mau = ContextCompat.getColor(tv.getContext(), xong ? R.color.hs_xanh : R.color.hs_do);
        tv.setText(xong ? "HOÀN TẤT" : "ĐÃ HỦY");
        tv.setTextColor(mau);
        tv.setBackgroundTintList(ColorStateList.valueOf(mau));
    }

    // {màu chữ, màu nền} của nhãn
    private static int[] mau(String ma) {
        if (ma == null) ma = "";
        switch (ma) {
            case "DA_NHAN":
                return new int[]{R.color.hs_chinh, R.color.hs_chinh_nhat};
            case "DANG_LAM":
            case "DANG_XU_LY":
                return new int[]{R.color.hs_vang, R.color.hs_vang_nhat};
            case "HOAN_TAT":
            case "DA_DUYET":
            case "DA_XU_LY":
                return new int[]{R.color.hs_xanh, R.color.hs_xanh_nhat};
            case "HUY":
            case "TU_CHOI":
                return new int[]{R.color.hs_do, R.color.hs_do_nhat};
            default:   // CHO_NHAN, CHO_THO_NHAN, CHO_DUYET, MOI...
                return new int[]{R.color.hs_phu, R.color.hs_phu_nhat};
        }
    }
}

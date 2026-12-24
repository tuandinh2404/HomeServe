package com.ctrlcctrlv.homeserve.common;

import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import com.ctrlcctrlv.homeserve.R;
import com.bumptech.glide.Glide;

import java.text.Normalizer;
import java.util.Locale;

// Ảnh minh họa cho từng loại dịch vụ.
//  - 6 ảnh danh mục đóng sẵn trong app (res/drawable-nodpi/dm_*.jpg, ảnh Pexels, miễn phí, không cần ghi nguồn).
//  - Dịch vụ có ảnh riêng (dich_vu.anh_url, quản trị tải lên) thì dùng ảnh riêng, lỗi / chưa có thì về ảnh danh mục.
// Chọn ảnh danh mục theo TÊN (bỏ dấu, chữ thường), vì id danh mục ở mỗi CSDL có thể khác nhau.
public final class AnhDanhMuc {

    private AnhDanhMuc() { }

    // Từ khóa → ảnh. Danh mục mới không khớp từ nào thì trả 0 (app hiện icon thay ảnh).
    private static final String[][] TU_KHOA = {
            {"may lanh", "dieu hoa"}, {"may giat", "tu lanh"}, {"son", "chong tham"},
            {"khoa", "cua"}, {"dien"}, {"nuoc"},
    };
    private static final int[] ANH = {
            R.drawable.dm_may_lanh, R.drawable.dm_may_giat, R.drawable.dm_son,
            R.drawable.dm_khoa_cua, R.drawable.dm_dien, R.drawable.dm_nuoc,
    };

    @DrawableRes
    public static int cua(@Nullable String tenDanhMuc) {
        String ten = boDau(tenDanhMuc);
        // Tên có nhiều từ khóa thì từ đứng trước thắng: "Sửa điện máy lạnh" → máy lạnh, không phải điện
        for (int i = 0; i < TU_KHOA.length; i++) {
            for (String tu : TU_KHOA[i]) {
                if ((" " + ten + " ").contains(" " + tu + " ")) return ANH[i];
            }
        }
        return 0;
    }

    // Hiện ảnh riêng (nếu có), không thì ảnh danh mục, không có nữa thì icon ảnh.
    public static void hien(ImageView iv, @Nullable String anhUrl, @Nullable String tenDanhMuc) {
        int macDinh = cua(tenDanhMuc);
        int thayThe = macDinh != 0 ? macDinh : R.drawable.ic_anh;
        if (anhUrl == null || anhUrl.isEmpty()) {
            if (macDinh != 0) {
                // Qua Glide để ảnh 960px được thu nhỏ đúng cỡ ô + nhớ đệm, không giải mã nguyên ảnh trên luồng chính
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                Glide.with(iv).load(macDinh).centerCrop().into(iv);
            } else {
                Glide.with(iv).clear(iv);
                iv.setScaleType(ImageView.ScaleType.CENTER);   // icon 24dp giữa ô, không phóng to
                iv.setImageResource(R.drawable.ic_anh);
            }
            return;
        }
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Glide.with(iv).load(anhUrl).placeholder(thayThe).error(thayThe).centerCrop().into(iv);
    }

    static String boDau(@Nullable String chu) {
        if (chu == null) return "";
        String khongDau = Normalizer.normalize(chu, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return khongDau.replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ").trim();
    }
}

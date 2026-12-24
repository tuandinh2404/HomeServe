package com.ctrlcctrlv.homeserve.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.data.model.BangCap;
import com.bumptech.glide.Glide;

// Tạo 1 thẻ bằng cấp (layout item_bang_cap) và đổ dữ liệu vào.
// Dùng chung: tab Hồ sơ của thợ và hộp duyệt hồ sơ của quản trị.
public final class TheBangCap {

    private TheBangCap() { }

    public static View tao(ViewGroup cha, BangCap bc) {
        View v = LayoutInflater.from(cha.getContext()).inflate(R.layout.item_bang_cap, cha, false);
        ((TextView) v.findViewById(R.id.tv_ten)).setText(bc.ten);
        ((TextView) v.findViewById(R.id.tv_phu)).setText(dongPhu(bc));

        // Luôn CENTER: ảnh thật đã được Glide cắt (centerCrop) vừa khít ô; icon 24dp (chưa có ảnh,
        // đang tải, link hỏng) thì nằm giữa ô nền xám đúng cỡ, không bị phóng to.
        // Không dùng padding: với ShapeableImageView, padding làm khung bo góc + nền xám co lại theo.
        ImageView iv = v.findViewById(R.id.iv_anh);
        iv.setScaleType(ImageView.ScaleType.CENTER);
        if (bc.anhUrl != null && !bc.anhUrl.isEmpty()) {
            Glide.with(iv).load(bc.anhUrl).centerCrop()
                    .placeholder(R.drawable.ic_bang_cap).error(R.drawable.ic_bang_cap).into(iv);
        } else {
            iv.setImageResource(R.drawable.ic_bang_cap);
        }
        return v;
    }

    // "Bằng cấp · Trường trung cấp nghề · 2017" (ô trống thì bỏ).
    // Nối tay vì String.join chỉ có từ Android 8, app chạy từ Android 7.
    static String dongPhu(BangCap bc) {
        StringBuilder sb = new StringBuilder(HangSo.tenHienThi(bc.loai));
        if (bc.noiCap != null && !bc.noiCap.isEmpty()) sb.append(" · ").append(bc.noiCap);
        if (bc.namCap != null) sb.append(" · ").append(bc.namCap);
        return sb.toString();
    }
}

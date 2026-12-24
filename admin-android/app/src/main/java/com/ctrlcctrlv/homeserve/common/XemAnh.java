package com.ctrlcctrlv.homeserve.common;

import android.app.Dialog;
import android.content.Context;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.bumptech.glide.Glide;

// Xem 1 ảnh (bằng cấp, giấy tờ) toàn màn hình, nền đen. Chạm vào ảnh hoặc bấm quay lại để đóng.
public final class XemAnh {

    private XemAnh() { }

    public static void mo(Context context, String url) {
        Dialog hop = new Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView iv = new ImageView(context);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setContentDescription("Ảnh, chạm để đóng");
        iv.setOnClickListener(v -> hop.dismiss());
        hop.setContentView(iv, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        Glide.with(context).load(url).fitCenter().into(iv);
        hop.show();
    }
}

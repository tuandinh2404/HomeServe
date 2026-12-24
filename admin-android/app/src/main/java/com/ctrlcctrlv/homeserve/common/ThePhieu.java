package com.ctrlcctrlv.homeserve.common;

import android.content.Context;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.ctrlcctrlv.homeserve.R;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.shape.EdgeTreatment;
import com.google.android.material.shape.ShapePath;

// Thẻ hình "phiếu sửa chữa" (giống app khách): hai mép trái / phải bị khoét nửa hình tròn
// ngay chỗ đường nét đứt (view con có id duong_xe), như cuống vé xé được.
// Khoét bằng HÌNH DẠNG của thẻ chứ không vẽ đè, nên nền trắng lẫn viền 1dp đều đi theo chỗ khuyết.
//
//   <com.ctrlcctrlv.homeserve.common.ThePhieu ...>
//       ... phần trên ...
//       <com.ctrlcctrlv.homeserve.common.DuongXe android:id="@+id/duong_xe" ... />
//       ... phần dưới ...
//   </com.ctrlcctrlv.homeserve.common.ThePhieu>
public class ThePhieu extends MaterialCardView {

    private final float banKinh;     // bán kính chỗ khuyết
    private float viTriCu = -1;      // tránh đặt lại hình dạng khi vị trí không đổi

    public ThePhieu(@NonNull Context context) {
        this(context, null);
    }

    public ThePhieu(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs, com.google.android.material.R.attr.materialCardViewStyle);
        banKinh = 7 * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        View duong = findViewById(R.id.duong_xe);
        if (duong == null || duong.getVisibility() != VISIBLE) return;
        // Tâm đường nét đứt, tính từ mép trên của thẻ
        float y = 0;
        for (View v = duong; v != this && v != null; v = (View) v.getParent()) y += v.getTop();
        y += duong.getHeight() / 2f;
        if (y == viTriCu) return;
        viTriCu = y;
        float cao = getHeight();
        // Mỗi mép thẳng bắt đầu SAU góc bo, nên trừ kích thước góc bo (14dp)
        float goc = getShapeAppearanceModel().getTopRightCornerSize().getCornerSize(new RectF(0, 0, getWidth(), cao));
        // Material vẽ viền theo chiều kim đồng hồ: mép phải đi từ trên xuống, mép trái từ dưới lên
        setShapeAppearanceModel(getShapeAppearanceModel().toBuilder()
                .setRightEdge(new Khuyet(y - goc, banKinh))
                .setLeftEdge(new Khuyet(cao - y - goc, banKinh))
                .build());
    }

    // Một mép thẳng có chỗ khuyết nửa tròn, tâm cách điểm đầu mép một đoạn "viTri"
    private static final class Khuyet extends EdgeTreatment {
        private final float viTri, r;

        Khuyet(float viTri, float r) {
            this.viTri = viTri;
            this.r = r;
        }

        @Override
        public void getEdgePath(float length, float center, float interpolation, @NonNull ShapePath p) {
            float c = Math.max(r, Math.min(length - r, viTri));
            p.lineTo(c - r, 0);
            // y dương = phía trong thẻ, nên cung đi qua (c, r) là khoét vào trong
            p.addArc(c - r, -r, c + r, r, 180, -180);
            p.lineTo(length, 0);
        }
    }
}

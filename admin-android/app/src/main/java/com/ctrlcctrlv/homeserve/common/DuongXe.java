package com.ctrlcctrlv.homeserve.common;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.color.MaterialColors;

// Đường nét đứt ngăn phần trên / phần dưới của ThePhieu (chỗ "xé" của phiếu).
// Chừa 2 đầu cho chỗ khuyết của thẻ. Vẽ từng gạch ngắn bằng drawLine:
// DashPathEffect bị vẽ thành nét liền trên một số máy bật tăng tốc phần cứng.
public class DuongXe extends View {

    private final Paint but = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float gach, ho, chua;

    public DuongXe(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float dp = getResources().getDisplayMetrics().density;
        gach = 5 * dp;    // độ dài một gạch
        ho = 4 * dp;      // khoảng trống giữa 2 gạch
        chua = 14 * dp;   // chừa mỗi đầu (bán kính chỗ khuyết 7dp + khoảng thở)
        but.setStrokeWidth(dp);
        but.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOutlineVariant));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        float y = getHeight() / 2f;
        for (float x = chua; x < getWidth() - chua; x += gach + ho) {
            canvas.drawLine(x, y, Math.min(x + gach, getWidth() - chua), y, but);
        }
    }
}

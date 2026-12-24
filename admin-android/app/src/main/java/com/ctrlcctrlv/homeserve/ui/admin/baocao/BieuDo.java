package com.ctrlcctrlv.homeserve.ui.admin.baocao;

import android.view.View;

import androidx.annotation.AttrRes;

import com.github.mikephil.charting.charts.BarLineChartBase;
import com.github.mikephil.charting.charts.Chart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.color.MaterialColors;

// Kiểu dáng chung cho mọi biểu đồ MPAndroidChart trong tab Báo cáo, để 3 biểu đồ trông giống nhau.
// Màu lấy từ theme của app (sáng / tối đều đúng), không viết cứng mã màu.
final class BieuDo {

    // Cỡ chữ trên biểu đồ (sp). Muốn chữ to hơn thì tăng số này.
    static final float CO_CHU = 12f;
    // Thời gian chạy hiệu ứng khi biểu đồ hiện ra (mili giây). 0 = tắt hiệu ứng.
    static final int THOI_GIAN_HIEU_UNG_MS = 500;

    private BieuDo() { }

    static int mau(View v, @AttrRes int thuocTinh) {
        return MaterialColors.getColor(v, thuocTinh);
    }

    static int mauChu(View v) {
        return mau(v, com.google.android.material.R.attr.colorOnSurface);
    }

    static int mauChuPhu(View v) {
        return mau(v, com.google.android.material.R.attr.colorOnSurfaceVariant);
    }

    // Phần dùng chung cho mọi loại biểu đồ
    static void ganKieuChung(Chart<?> c) {
        c.getDescription().setEnabled(false);
        // Biểu đồ nằm trong trang cuộn: tắt chạm/phóng to để vuốt lên xuống không bị biểu đồ "giành"
        c.setTouchEnabled(false);
        c.setNoDataText("");
        c.setNoDataTextColor(mauChuPhu(c));
        Legend chuGiai = c.getLegend();
        chuGiai.setTextColor(mauChu(c));
        chuGiai.setTextSize(CO_CHU);
        chuGiai.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        chuGiai.setHorizontalAlignment(Legend.LegendHorizontalAlignment.LEFT);
        chuGiai.setDrawInside(false);
    }

    // Biểu đồ có trục (cột, đường): trục X ở dưới (biểu đồ ngang thì ở bên trái), trục số bắt đầu từ 0
    static void ganKieuTruc(BarLineChartBase<?> c) {
        ganKieuChung(c);
        int chu = mauChuPhu(c);
        int luoi = mau(c, com.google.android.material.R.attr.colorOutlineVariant);

        XAxis x = c.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setDrawGridLines(false);
        x.setGranularity(1f);
        x.setTextColor(chu);
        x.setTextSize(CO_CHU);
        x.setAxisLineColor(luoi);

        YAxis y = c.getAxisLeft();
        y.setAxisMinimum(0f);
        y.setGranularity(1f);
        y.setTextColor(chu);
        y.setTextSize(CO_CHU);
        y.setGridColor(luoi);
        y.setDrawAxisLine(false);
        c.getAxisRight().setEnabled(false);
        c.setExtraBottomOffset(4f);
    }

    // Không có dữ liệu: xóa biểu đồ cũ và hiện câu thông báo ngay trong khung biểu đồ
    static void trong(Chart<?> c, String thongBao) {
        c.clear();
        c.setNoDataText(thongBao);
        c.invalidate();
    }

    // 75.0 → "1 giờ 15 phút", 45.0 → "45 phút", null → "—"
    static String phut(Double soPhut) {
        if (soPhut == null) return "—";
        long m = Math.round(soPhut);
        if (m < 60) return m + " phút";
        long gio = m / 60, du = m % 60;
        return du == 0 ? gio + " giờ" : gio + " giờ " + du + " phút";
    }

    // Số trên đầu cột: hiện số nguyên (5 chứ không phải 5.0)
    static final ValueFormatter SO_NGUYEN = new ValueFormatter() {
        @Override
        public String getFormattedValue(float value) {
            return String.valueOf(Math.round(value));
        }
    };
}

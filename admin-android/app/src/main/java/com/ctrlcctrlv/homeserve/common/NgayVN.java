package com.ctrlcctrlv.homeserve.common;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

// Ngày giờ theo GIỜ VIỆT NAM, dùng cho báo cáo và công nợ.
//   NgayVN.homNay()                          → "2026-12-16"   (gửi lên API ?tu=&den=)
//   NgayVN.lui("2026-12-16", 29)             → "2026-11-17"
//   NgayVN.ngayNgan("2026-12-16")            → "16/12"        (nhãn trục biểu đồ)
//   NgayVN.ngayDayDu("2026-12-16")           → "16/12/2026"
//   NgayVN.hien("2026-12-15T04:18:01.325Z")  → "15/12/2026 11:18"
// Server gửi thời điểm theo giờ quốc tế (UTC, có chữ Z ở cuối). Hàm hien() đổi sang giờ Việt Nam,
// nên điện thoại để múi giờ nào cũng hiện đúng giờ Việt Nam.
public final class NgayVN {

    private static final TimeZone GIO_VN = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
    private static final TimeZone GIO_UTC = TimeZone.getTimeZone("UTC");

    private NgayVN() { }

    public static String homNay() {
        return dinhDang("yyyy-MM-dd", GIO_VN).format(new Date());
    }

    // Lùi "soNgay" ngày tính từ ngày "yyyy-MM-dd"
    public static String lui(String ngay, int soNgay) {
        SimpleDateFormat f = dinhDang("yyyy-MM-dd", GIO_VN);
        try {
            Calendar c = Calendar.getInstance(GIO_VN);
            c.setTime(f.parse(ngay));
            c.add(Calendar.DAY_OF_MONTH, -soNgay);
            return f.format(c.getTime());
        } catch (ParseException e) {
            return ngay;
        }
    }

    // "2026-12-16" → "16/12"
    public static String ngayNgan(String ngay) {
        if (ngay == null || ngay.length() < 10) return ngay == null ? "" : ngay;
        return ngay.substring(8, 10) + "/" + ngay.substring(5, 7);
    }

    // "2026-12-16" → "16/12/2026"
    public static String ngayDayDu(String ngay) {
        if (ngay == null || ngay.length() < 10) return ngay == null ? "" : ngay;
        return ngayNgan(ngay) + "/" + ngay.substring(0, 4);
    }

    // Thời điểm server gửi (UTC) → "dd/MM/yyyy HH:mm" giờ Việt Nam. Đọc không được thì trả nguyên chuỗi.
    public static String hien(String thoiDiem) {
        if (thoiDiem == null) return "";
        SimpleDateFormat doc = dinhDang("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", GIO_UTC);
        try {
            Date d = doc.parse(thoiDiem);
            return dinhDang("dd/MM/yyyy HH:mm", GIO_VN).format(d);
        } catch (ParseException e) {
            return thoiDiem;
        }
    }

    // Thời điểm server gửi (UTC) → "13:22 · T2, 21/12" giờ Việt Nam (khác năm nay thì thêm "/2025").
    // Dùng trên thẻ đơn, giống app khách. Đọc không được thì trả nguyên chuỗi.
    public static String gio(String thoiDiem) {
        if (thoiDiem == null) return "";
        try {
            Date d = dinhDang("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", GIO_UTC).parse(thoiDiem);
            Calendar c = Calendar.getInstance(GIO_VN);
            c.setTime(d);
            String[] thu = {"CN", "T2", "T3", "T4", "T5", "T6", "T7"};
            String s = dinhDang("HH:mm", GIO_VN).format(d) + " · " + thu[c.get(Calendar.DAY_OF_WEEK) - 1]
                    + ", " + dinhDang("dd/MM", GIO_VN).format(d);
            if (c.get(Calendar.YEAR) != Calendar.getInstance(GIO_VN).get(Calendar.YEAR)) s += "/" + c.get(Calendar.YEAR);
            return s;
        } catch (ParseException e) {
            return thoiDiem;
        }
    }

    // SimpleDateFormat không dùng chung giữa nhiều luồng được, nên mỗi lần gọi tạo cái mới
    private static SimpleDateFormat dinhDang(String mau, TimeZone muiGio) {
        SimpleDateFormat f = new SimpleDateFormat(mau, Locale.US);
        f.setTimeZone(muiGio);
        f.setLenient(false);
        return f;
    }
}

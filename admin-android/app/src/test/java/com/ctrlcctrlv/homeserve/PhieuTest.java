package com.ctrlcctrlv.homeserve;

import static org.junit.Assert.assertEquals;

import com.ctrlcctrlv.homeserve.common.NgayVN;
import com.ctrlcctrlv.homeserve.common.Phieu;
import com.ctrlcctrlv.homeserve.common.TienTe;

import org.junit.Test;

// Các chữ hiện trên thẻ đơn kiểu "phiếu" (item_yeu_cau.xml, item_viec_tho.xml)
public class PhieuTest {

    @Test
    public void soPhieu_du6ChuSo() {
        assertEquals("Số 000124", Phieu.so(124));
        assertEquals("Số 1234567", Phieu.so(1234567));
    }

    @Test
    public void diaChi_khongLapKhuVuc() {
        assertEquals("12 Lê Lợi, Quận 1", Phieu.diaChi("12 Lê Lợi", "Quận 1"));
        assertEquals("12 Lê Lợi, quận 1", Phieu.diaChi("12 Lê Lợi, quận 1", "Quận 1"));   // đã có (khác hoa/thường)
        assertEquals("12 Lê Lợi", Phieu.diaChi("12 Lê Lợi", null));
        assertEquals("Quận 1", Phieu.diaChi(null, "Quận 1"));
    }

    @Test
    public void gioHen_gioVietNam_thuNgay() {
        // 06:22 UTC = 13:22 giờ Việt Nam; 22/12/2025 là thứ Hai; khác năm nay nên có "/2025"
        assertEquals("13:22 · T2, 22/12/2025", NgayVN.gio("2025-12-22T06:22:00.000Z"));
        assertEquals("abc", NgayVN.gio("abc"));   // đọc không được thì trả nguyên chuỗi
    }

    @Test
    public void tien_khongNgatDong_vaDocLaiDuoc() {
        assertEquals("1.100.000\u00A0đ", TienTe.hien(1100000));
        assertEquals(Long.valueOf(1100000), TienTe.doc(TienTe.hien(1100000)));
    }
}

package com.ctrlcctrlv.homeserve.ui.tho.baogia;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.ctrlcctrlv.homeserve.data.model.BaoGia;
import com.ctrlcctrlv.homeserve.data.model.ChiTietDon;
import com.google.gson.Gson;

import org.junit.Test;

import java.util.List;

// Phiếu báo giá: đọc JSON thật của GET /yeu-cau/{id}, chia nhóm theo loại, dòng "số lượng × đơn giá".
public class PhieuBaoGiaTest {

    private static final String JSON = "{\"id\":7,\"dich_vu_id\":2,\"ten_dich_vu\":\"Thay ổ cắm\",\"trang_thai\":\"DANG_LAM\","
            + "\"bao_gia\":["
            + "{\"id\":1,\"hang_muc\":\"Ổ cắm âm tường\",\"loai\":\"VAT_TU\",\"don_vi\":\"cái\",\"ghi_chu\":\"Hàng Panasonic\","
            + "\"so_luong\":2,\"don_gia\":85000,\"thanh_tien\":170000,\"vuot_tran\":false,\"da_xem_xet\":false},"
            + "{\"id\":2,\"hang_muc\":\"Công lắp\",\"loai\":\"CONG_THO\",\"don_vi\":null,\"ghi_chu\":null,"
            + "\"so_luong\":1,\"don_gia\":150000,\"thanh_tien\":150000,\"vuot_tran\":false,\"da_xem_xet\":false},"
            + "{\"id\":3,\"hang_muc\":\"Dòng cũ\",\"so_luong\":1,\"don_gia\":50000,\"thanh_tien\":50000}"
            + "]}";

    @Test
    public void chiaNhomTheoLoai() {
        ChiTietDon don = new Gson().fromJson(JSON, ChiTietDon.class);
        List<BaoGia> vatTu = TaoBaoGiaActivity.trongNhom(don.baoGia, "VAT_TU");
        List<BaoGia> congTho = TaoBaoGiaActivity.trongNhom(don.baoGia, "CONG_THO");
        assertEquals(1, vatTu.size());
        assertEquals("Hàng Panasonic", vatTu.get(0).ghiChu);
        // Dòng trước nâng cấp (không có "loai") tính là Công thợ, giống mặc định của server
        assertEquals(2, congTho.size());
        assertTrue(TaoBaoGiaActivity.trongNhom(don.baoGia, "PHI_KHAC").isEmpty());
    }

    @Test
    public void dongSoLuongCoVaKhongCoDonVi() {
        ChiTietDon don = new Gson().fromJson(JSON, ChiTietDon.class);
        assertEquals("2 cái × 85.000\u00A0đ", TaoBaoGiaActivity.dongSoLuong(don.baoGia.get(0)));
        assertEquals("1 × 150.000\u00A0đ", TaoBaoGiaActivity.dongSoLuong(don.baoGia.get(1)));
    }
}

package com.ctrlcctrlv.homeserve;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.ctrlcctrlv.homeserve.data.model.ChiTietDon;
import com.ctrlcctrlv.homeserve.data.model.DichVu;
import com.ctrlcctrlv.homeserve.data.model.HoSoTho;
import com.ctrlcctrlv.homeserve.data.model.KhieuNai;
import com.google.gson.Gson;

import org.junit.Test;

// JSON mẫu đúng dạng server gửi (phần "data" sau khi BocDataConverterFactory bóc).
// Mục đích: sai 1 tên trường (@SerializedName) là test đỏ ngay, khỏi đợi chạy app mới thấy ô trống.
public class ModelMoiTest {

    private final Gson gson = new Gson();

    @Test
    public void docHoSoTho() {
        // diem_tb là chuỗi (cột NUMERIC) và model không có trường này → Gson bỏ qua, không lỗi
        String json = "{\"id\":5,\"nguoi_dung_id\":9,\"ho_ten\":\"Lê Văn Nước\",\"email\":\"a@b.vn\","
                + "\"sdt\":\"0901234567\",\"ten_nghe\":\"Điện nước\",\"ten_khu_vuc\":\"Quận 1\","
                + "\"kinh_nghiem_nam\":3,\"chung_chi_url\":null,\"giay_to_url\":null,"
                + "\"trang_thai_duyet\":\"CHO_DUYET\",\"ly_do_tu_choi\":null,\"diem_tb\":\"0.0\","
                + "\"so_viec\":0,\"tao_luc\":\"2026-12-20T03:00:00.000Z\"}";
        HoSoTho h = gson.fromJson(json, HoSoTho.class);
        assertEquals("Lê Văn Nước", h.hoTen);
        assertEquals("Quận 1", h.tenKhuVuc);
        assertEquals(3, h.kinhNghiemNam);
        assertEquals("CHO_DUYET", h.trangThaiDuyet);
        assertNull(h.lyDoTuChoi);
    }

    @Test
    public void docKhieuNai() {
        String json = "{\"id\":2,\"yeu_cau_id\":40,\"khach_id\":7,\"loai\":\"GIA_VUOT_TRAN\","
                + "\"noi_dung\":\"Tính đắt\",\"trang_thai\":\"MOI\",\"quyet_dinh\":null,"
                + "\"ten_khach\":\"Khách A\",\"ten_dich_vu\":\"Sửa ổ cắm\",\"tho_id\":3,\"ten_tho\":\"Thợ B\"}";
        KhieuNai k = gson.fromJson(json, KhieuNai.class);
        assertEquals(40, k.yeuCauId);
        assertEquals("GIA_VUOT_TRAN", k.loai);
        assertEquals("Thợ B", k.tenTho);
    }

    @Test
    public void docDichVu() {
        String json = "{\"id\":4,\"danh_muc_id\":1,\"ten\":\"Sửa ổ cắm\",\"mo_ta\":null,"
                + "\"don_vi\":\"cái\",\"gia_san\":100000,\"gia_tran\":250000}";
        DichVu d = gson.fromJson(json, DichVu.class);
        assertEquals(1, d.danhMucId);
        assertEquals(100000L, d.giaSan);
        assertEquals(250000L, d.giaTran);
        assertEquals("cái", d.donVi);
    }

    @Test
    public void docChiTietDonCoBaoGia() {
        // GET /yeu-cau/{id}: thanh_tien do CSDL tự tính, vuot_tran do server tính
        String json = "{\"id\":40,\"dich_vu_id\":4,\"ten_dich_vu\":\"Sửa ổ cắm\",\"trang_thai\":\"DANG_LAM\","
                + "\"bao_gia\":[{\"id\":11,\"yeu_cau_id\":40,\"hang_muc\":\"Thay ổ\",\"so_luong\":2,"
                + "\"don_gia\":300000,\"thanh_tien\":600000,\"vuot_tran\":true,\"da_xem_xet\":false}]}";
        ChiTietDon c = gson.fromJson(json, ChiTietDon.class);
        assertEquals(4, c.dichVuId);
        assertEquals(1, c.baoGia.size());
        assertEquals(600000L, c.baoGia.get(0).thanhTien);
        assertTrue(c.baoGia.get(0).vuotTran);
    }
}

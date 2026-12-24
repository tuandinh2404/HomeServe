package com.ctrlcctrlv.homeserve.common;

import static org.junit.Assert.assertEquals;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.data.model.BangCap;

import org.junit.Test;

// Ảnh theo danh mục (chọn theo tên, bỏ dấu) và dòng phụ của thẻ bằng cấp.
public class AnhVaBangCapTest {

    @Test
    public void anhDungChoSauDanhMucCuaSeed() {
        assertEquals(R.drawable.dm_dien, AnhDanhMuc.cua("Điện"));
        assertEquals(R.drawable.dm_nuoc, AnhDanhMuc.cua("Nước"));
        assertEquals(R.drawable.dm_may_lanh, AnhDanhMuc.cua("Máy lạnh"));
        assertEquals(R.drawable.dm_may_giat, AnhDanhMuc.cua("Máy giặt - Tủ lạnh"));
        assertEquals(R.drawable.dm_son, AnhDanhMuc.cua("Sơn - Chống thấm"));
        assertEquals(R.drawable.dm_khoa_cua, AnhDanhMuc.cua("Khóa - Cửa"));
    }

    @Test
    public void tenLaHoacMoiThiKhongCoAnh() {
        // Tên có nhiều từ khóa: "máy lạnh" được xét trước "điện"
        assertEquals(R.drawable.dm_may_lanh, AnhDanhMuc.cua("Sửa điện máy lạnh"));
        assertEquals(R.drawable.dm_may_lanh, AnhDanhMuc.cua("ĐIỀU HÒA"));
        assertEquals(0, AnhDanhMuc.cua("Vệ sinh nhà"));
        assertEquals(0, AnhDanhMuc.cua(null));
        // "son" là cả chữ, không khớp nhầm trong chữ khác (vd "sơn" ≠ "sonar")
        assertEquals(0, AnhDanhMuc.cua("Sonar"));
    }

    @Test
    public void boDauDungChuD() {
        assertEquals("dien nuoc", AnhDanhMuc.boDau("  Điện – Nước "));
    }

    @Test
    public void dongPhuBoOTrong() {
        BangCap bc = new BangCap();
        bc.loai = "CHUNG_CHI";
        bc.ten = "Chứng chỉ an toàn điện";
        assertEquals("Chứng chỉ", TheBangCap.dongPhu(bc));
        bc.noiCap = "Trung tâm dạy nghề";
        bc.namCap = 2021;
        assertEquals("Chứng chỉ · Trung tâm dạy nghề · 2021", TheBangCap.dongPhu(bc));
    }
}

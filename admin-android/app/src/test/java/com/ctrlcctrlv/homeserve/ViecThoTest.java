package com.ctrlcctrlv.homeserve;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.ctrlcctrlv.homeserve.data.model.ViecTho;
import com.google.gson.Gson;

import org.junit.Test;

// Kiểm tra model ViecTho đọc đúng JSON thật của GET /tho/toi/viec
// và chỉ cho thao tác hợp lệ với từng trạng thái.
public class ViecThoTest {

    private ViecTho doc(String pc, String yc) {
        String json = "{\"phan_cong_id\":7,\"yeu_cau_id\":60,\"trang_thai_phan_cong\":\"" + pc
                + "\",\"trang_thai_yeu_cau\":\"" + yc + "\",\"mo_ta\":\"Ống nước rò\"}";
        return new Gson().fromJson(json, ViecTho.class);
    }

    @Test
    public void docDungHaiMa() {
        ViecTho v = doc("CHO_THO_NHAN", "CHO_NHAN");
        assertEquals(7, v.phanCongId);
        assertEquals(60, v.yeuCauId);
    }

    @Test
    public void choThoNhan_chiDuocNhanHoacTuChoi() {
        ViecTho v = doc("CHO_THO_NHAN", "CHO_NHAN");
        assertTrue(v.choToiTraLoi());
        assertFalse(v.choBatDau());
        assertEquals("Chờ bạn trả lời", v.trangThaiHienThi());
        assertEquals("CHO_THO_NHAN", v.maTrangThai());   // màu nhãn: xám
    }

    @Test
    public void daNhan_chiDuocBatDau() {
        ViecTho v = doc("DA_NHAN", "DA_NHAN");
        assertFalse(v.choToiTraLoi());
        assertTrue(v.choBatDau());
        assertEquals("Đã nhận", v.trangThaiHienThi());
    }

    @Test
    public void dangLam_tuChoi_huy_khongCoThaoTac() {
        assertEquals("Đang làm", doc("DA_NHAN", "DANG_LAM").trangThaiHienThi());
        assertEquals("Từ chối", doc("TU_CHOI", "CHO_NHAN").trangThaiHienThi());
        // khách hủy khi thợ chưa trả lời → hiện "Đã hủy", không cho nhận
        ViecTho huy = doc("CHO_THO_NHAN", "HUY");
        assertEquals("Đã hủy", huy.trangThaiHienThi());
        assertEquals("HUY", huy.maTrangThai());          // màu nhãn + con dấu: đỏ
        assertFalse(huy.choToiTraLoi());
        assertFalse(doc("DA_NHAN", "DANG_LAM").choBatDau());
    }
}

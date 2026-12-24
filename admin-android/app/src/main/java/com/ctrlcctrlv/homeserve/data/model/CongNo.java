package com.ctrlcctrlv.homeserve.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

// Công nợ hoa hồng của thợ, khớp JSON trong backend/api.md (mục "Công nợ hoa hồng").
// Mọi số tiền là VND, số nguyên → dùng long.
public final class CongNo {

    private CongNo() { }

    // GET /cong-no?conNo=true
    public static class DanhSach {
        @SerializedName("tong_con_no") public long tongConNo;
        @SerializedName("du_lieu") public List<Tho> duLieu;
    }

    // 1 dòng trong danh sách: tổng hợp công nợ của 1 thợ
    public static class Tho {
        @SerializedName("tho_id") public int thoId;
        @SerializedName("ho_ten") public String hoTen;
        @SerializedName("sdt") public String sdt;
        @SerializedName("so_don_da_thanh_toan") public int soDonDaThanhToan;
        @SerializedName("tong_doanh_thu") public long tongDoanhThu;
        @SerializedName("hoa_hong_phat_sinh") public long hoaHongPhatSinh;
        @SerializedName("da_nop") public long daNop;
        @SerializedName("con_no") public long conNo;
    }

    // GET /tho/:id/cong-no: phần tổng hợp như trên + 2 danh sách lịch sử
    public static class ChiTiet extends Tho {
        @SerializedName("thanh_toan") public List<ThanhToan> thanhToan;
        @SerializedName("lich_su_nop") public List<LanNop> lichSuNop;
    }

    public static class ThanhToan {
        @SerializedName("yeu_cau_id") public int yeuCauId;
        @SerializedName("ten_dich_vu") public String tenDichVu;
        @SerializedName("tong_tien") public long tongTien;
        @SerializedName("ti_le_hoa_hong") public double tiLeHoaHong;
        @SerializedName("hoa_hong_san") public long hoaHongSan;
        @SerializedName("hinh_thuc") public String hinhThuc;
        @SerializedName("thoi_diem") public String thoiDiem;
    }

    public static class LanNop {
        @SerializedName("id") public int id;
        @SerializedName("so_tien") public long soTien;
        @SerializedName("ngay_nop") public String ngayNop;
        @SerializedName("ghi_chu") public String ghiChu;
        @SerializedName("nguoi_ghi") public String nguoiGhi;
    }

    // POST /tho/:id/nop-hoa-hong → 201 { nop, cong_no }. App chỉ cần số dư mới.
    public static class KetQuaNop {
        @SerializedName("cong_no") public SoDu congNo;
    }

    public static class SoDu {
        @SerializedName("hoa_hong_phat_sinh") public long hoaHongPhatSinh;
        @SerializedName("da_nop") public long daNop;
        @SerializedName("con_no") public long conNo;
    }
}

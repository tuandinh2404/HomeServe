package com.ctrlcctrlv.homeserve.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

// Dữ liệu 3 báo cáo của quản trị, khớp đúng JSON trong backend/api.md (mục "Báo cáo").
// Mỗi báo cáo là 1 lớp con bên trong. Số có thể null (vd trung bình khi chưa có dữ liệu) thì dùng Double.
public final class BaoCao {

    private BaoCao() { }

    // GET /bao-cao/dich-vu-pho-bien
    public static class DichVuPhoBien {
        @SerializedName("tu") public String tu;
        @SerializedName("den") public String den;
        @SerializedName("tong_yeu_cau") public int tongYeuCau;
        @SerializedName("du_lieu") public List<DongDichVu> duLieu;
    }

    public static class DongDichVu {
        @SerializedName("dich_vu_id") public int dichVuId;
        @SerializedName("ten_dich_vu") public String tenDichVu;
        @SerializedName("ten_danh_muc") public String tenDanhMuc;
        @SerializedName("so_yeu_cau") public int soYeuCau;
        @SerializedName("so_hoan_tat") public int soHoanTat;
        @SerializedName("so_huy") public int soHuy;
    }

    // GET /bao-cao/thoi-gian-phan-hoi  (đơn vị: phút)
    public static class ThoiGianPhanHoi {
        @SerializedName("tu") public String tu;
        @SerializedName("den") public String den;
        @SerializedName("tong_quan") public TongQuan tongQuan;
        @SerializedName("theo_ngay") public List<NgayPhanHoi> theoNgay;
    }

    public static class TongQuan {
        @SerializedName("so_yeu_cau_da_phan_cong") public int soYeuCauDaPhanCong;
        @SerializedName("tb_phut_phan_cong") public Double tbPhutPhanCong;
        @SerializedName("so_yeu_cau_chua_phan_cong") public int soYeuCauChuaPhanCong;
        @SerializedName("so_luot_tho_tra_loi") public int soLuotThoTraLoi;
        @SerializedName("tb_phut_tho_tra_loi") public Double tbPhutThoTraLoi;
        @SerializedName("so_luot_tho_chua_tra_loi") public int soLuotThoChuaTraLoi;
    }

    public static class NgayPhanHoi {
        @SerializedName("ngay") public String ngay;
        @SerializedName("so_yeu_cau_da_phan_cong") public int soYeuCauDaPhanCong;
        @SerializedName("tb_phut_phan_cong") public Double tbPhutPhanCong;
        @SerializedName("so_luot_tho_tra_loi") public int soLuotThoTraLoi;
        @SerializedName("tb_phut_tho_tra_loi") public Double tbPhutThoTraLoi;
    }

    // GET /bao-cao/tho-bi-khieu-nai
    public static class ThoBiKhieuNai {
        @SerializedName("tu") public String tu;
        @SerializedName("den") public String den;
        @SerializedName("tong_khieu_nai") public int tongKhieuNai;
        @SerializedName("du_lieu") public List<DongKhieuNai> duLieu;
    }

    public static class DongKhieuNai {
        @SerializedName("tho_id") public int thoId;
        @SerializedName("ho_ten") public String hoTen;
        @SerializedName("sdt") public String sdt;
        @SerializedName("ten_nghe") public String tenNghe;
        @SerializedName("diem_tb") public Double diemTb;
        @SerializedName("so_khieu_nai") public int soKhieuNai;
        @SerializedName("so_chua_xu_ly") public int soChuaXuLy;
        @SerializedName("so_gia_vuot_tran") public int soGiaVuotTran;
        @SerializedName("so_chat_luong") public int soChatLuong;
        @SerializedName("so_thai_do") public int soThaiDo;
        @SerializedName("so_khac") public int soKhac;
    }
}

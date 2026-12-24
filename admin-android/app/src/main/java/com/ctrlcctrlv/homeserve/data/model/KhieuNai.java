package com.ctrlcctrlv.homeserve.data.model;

import com.google.gson.annotations.SerializedName;

// Một khiếu nại trong GET /khieu-nai (chỉ quản trị xem).
public class KhieuNai {
    @SerializedName("id") public int id;
    @SerializedName("yeu_cau_id") public int yeuCauId;
    @SerializedName("loai") public String loai;               // GIA_VUOT_TRAN / CHAT_LUONG / THAI_DO / KHAC
    @SerializedName("noi_dung") public String noiDung;
    @SerializedName("trang_thai") public String trangThai;    // MOI / DANG_XU_LY / DA_XU_LY
    @SerializedName("quyet_dinh") public String quyetDinh;
    @SerializedName("ten_khach") public String tenKhach;
    @SerializedName("ten_dich_vu") public String tenDichVu;
    @SerializedName("ten_tho") public String tenTho;
    @SerializedName("tao_luc") public String taoLuc;
}

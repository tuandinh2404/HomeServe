package com.ctrlcctrlv.homeserve.data.model;

import com.google.gson.annotations.SerializedName;

// Một dòng báo giá (bảng bao_gia_chi_tiet). Dùng ở 3 chỗ:
//   GET /bao-gia-chi-tiet        (quản trị: dòng vượt trần, có thêm ten_dich_vu + gia_tran)
//   POST /bao-gia-chi-tiet       (thợ thêm 1 dòng, server trả lại dòng đó kèm vuot_tran)
//   GET /yeu-cau/{id} → bao_gia  (thợ xem các dòng đã gửi của đơn)
// Tiền là INTEGER trong CSDL nên server gửi số, đọc thẳng vào long.
public class BaoGia {
    @SerializedName("id") public int id;
    @SerializedName("yeu_cau_id") public int yeuCauId;
    @SerializedName("ten_dich_vu") public String tenDichVu;
    @SerializedName("hang_muc") public String hangMuc;
    @SerializedName("loai") public String loai;        // VAT_TU / CONG_THO / PHI_KHAC
    @SerializedName("don_vi") public String donVi;     // null = dùng đơn vị của dịch vụ
    @SerializedName("ghi_chu") public String ghiChu;
    @SerializedName("so_luong") public long soLuong;
    @SerializedName("don_gia") public long donGia;
    @SerializedName("thanh_tien") public long thanhTien;
    @SerializedName("gia_tran") public long giaTran;
    @SerializedName("vuot_tran") public boolean vuotTran;
    @SerializedName("da_xem_xet") public boolean daXemXet;
    @SerializedName("tao_luc") public String taoLuc;
}

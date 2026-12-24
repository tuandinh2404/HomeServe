package com.ctrlcctrlv.homeserve.data.model;

import com.ctrlcctrlv.homeserve.common.HangSo;
import com.google.gson.annotations.SerializedName;

// Một dòng của GET /tho/toi/viec (việc được giao cho thợ đang đăng nhập).
// Server KHÔNG trả "id" mà trả 2 mã riêng, mỗi mã dùng cho một API:
//   phanCongId → PATCH /phan-cong/{id}/nhan      (Nhận / Từ chối)
//   yeuCauId   → PATCH /yeu-cau/{id}/trang-thai  (Bắt đầu làm)
// Vì vậy không dùng chung model YeuCau được: YeuCau.id sẽ luôn bằng 0.
public class ViecTho {

    @SerializedName("phan_cong_id")
    public int phanCongId;

    @SerializedName("yeu_cau_id")
    public int yeuCauId;

    @SerializedName("trang_thai_phan_cong")
    public String trangThaiPhanCong;

    @SerializedName("trang_thai_yeu_cau")
    public String trangThaiYeuCau;

    @SerializedName("mo_ta")
    public String moTa;

    @SerializedName("dia_chi")
    public String diaChi;

    @SerializedName("thoi_gian_mong_muon")
    public String thoiGianMongMuon;

    // Thợ đang được hỏi: lượt giao còn chờ trả lời và đơn vẫn đang chờ nhận
    public boolean choToiTraLoi() {
        return HangSo.TrangThaiPhanCong.CHO_THO_NHAN.equals(trangThaiPhanCong)
                && HangSo.TrangThaiYeuCau.CHO_NHAN.equals(trangThaiYeuCau);
    }

    // Thợ đã nhận nhưng chưa bắt đầu làm
    public boolean choBatDau() {
        return HangSo.TrangThaiPhanCong.DA_NHAN.equals(trangThaiPhanCong)
                && HangSo.TrangThaiYeuCau.DA_NHAN.equals(trangThaiYeuCau);
    }

    // Đang làm: lúc thợ được gửi báo giá (server chỉ nhận báo giá khi đơn DANG_LAM)
    public boolean dangLam() {
        return HangSo.TrangThaiPhanCong.DA_NHAN.equals(trangThaiPhanCong)
                && HangSo.TrangThaiYeuCau.DANG_LAM.equals(trangThaiYeuCau);
    }

    // Chữ hiện trên thẻ. Chưa nhận / đã từ chối → theo lượt giao; đã nhận hoặc khách hủy → theo đơn.
    public String trangThaiHienThi() {
        if (choToiTraLoi()) return "Chờ bạn trả lời";
        return HangSo.tenHienThi(maTrangThai());
    }

    // Mã trạng thái dùng cho chữ + màu nhãn (Phieu.nhan) và con dấu (Phieu.conDau)
    public String maTrangThai() {
        boolean theoDon = HangSo.TrangThaiPhanCong.DA_NHAN.equals(trangThaiPhanCong)
                || HangSo.TrangThaiYeuCau.HUY.equals(trangThaiYeuCau);
        return theoDon ? trangThaiYeuCau : trangThaiPhanCong;
    }
}

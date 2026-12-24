package com.ctrlcctrlv.homeserve.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

// Phần cần dùng của GET /yeu-cau/{id} (thợ được gán xem đơn của mình để báo giá).
public class ChiTietDon {
    @SerializedName("id") public int id;
    @SerializedName("dich_vu_id") public int dichVuId;
    @SerializedName("ten_dich_vu") public String tenDichVu;
    @SerializedName("trang_thai") public String trangThai;
    @SerializedName("bao_gia") public List<BaoGia> baoGia;
}

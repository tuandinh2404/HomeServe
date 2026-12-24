package com.ctrlcctrlv.homeserve.data.model;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

// Một dịch vụ + bảng giá tham chiếu (GET /dich-vu, GET /dich-vu/{id}/bang-gia).
// Serializable để gửi nguyên đối tượng sang màn sửa qua Intent.
public class DichVu implements Serializable {
    @SerializedName("id") public int id;
    @SerializedName("danh_muc_id") public int danhMucId;
    @SerializedName("ten") public String ten;
    @SerializedName("mo_ta") public String moTa;
    @SerializedName("gia_san") public long giaSan;
    @SerializedName("gia_tran") public long giaTran;
    @SerializedName("don_vi") public String donVi;
    @SerializedName("anh_url") public String anhUrl;   // null = dùng ảnh có sẵn của danh mục
}

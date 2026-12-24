package com.ctrlcctrlv.homeserve.data.model;

import com.google.gson.annotations.SerializedName;

public class YeuCau {
    public int id;

    @SerializedName("ten_dich_vu")
    public String tenDichVu;

    @SerializedName("ten_khu_vuc")
    public String tenKhuVuc;

    @SerializedName("ten_khach")
    public String tenKhach;

    @SerializedName("dia_chi")
    public String diaChi;

    @SerializedName("thoi_gian_mong_muon")
    public String thoiGianMongMuon;

    @SerializedName("trang_thai")
    public String trangThai;

    @SerializedName("tao_luc")
    public String taoLuc;

    public YeuCau() {
    }

    public YeuCau(int id, String tenDichVu, String diaChi, String thoiGianMongMuon, String trangThai) {
        this.id = id;
        this.tenDichVu = tenDichVu;
        this.diaChi = diaChi;
        this.thoiGianMongMuon = thoiGianMongMuon;
        this.trangThai = trangThai;
    }
}
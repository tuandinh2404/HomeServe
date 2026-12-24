package com.ctrlcctrlv.homeserve.data.model;

import com.google.gson.annotations.SerializedName;

public class DanhMuc {
    @SerializedName("id")
    private int id;

    @SerializedName("ten")
    private String ten;

    @SerializedName("so_dich_vu")
    private int soDichVu;

    public DanhMuc() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTen() {
        return ten;
    }

    public void setTen(String ten) {
        this.ten = ten;
    }

    public int getSoDichVu() {
        return soDichVu;
    }

    public void setSoDichVu(int soDichVu) {
        this.soDichVu = soDichVu;
    }

    // Spinner chọn nghề (form đăng ký thợ, hồ sơ thợ) hiện chữ bằng toString()
    @Override
    public String toString() {
        return ten == null ? "" : ten;
    }
}
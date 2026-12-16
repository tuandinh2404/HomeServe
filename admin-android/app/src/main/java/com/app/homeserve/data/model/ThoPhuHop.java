package com.app.homeserve.data.model;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

public class ThoPhuHop {
    public int id;

    @SerializedName(value = "ho_ten", alternate = {"ten", "hoTen"})
    public String hoTen;

    @SerializedName(value = "danh_gia", alternate = {"diem_danh_gia", "so_sao"})
    public Double danhGia;

    @NonNull
    @Override
    public String toString() {
        String ten = (hoTen != null && !hoTen.isEmpty()) ? hoTen : ("Thợ #" + id);
        if (danhGia != null) {
            return ten + " (" + danhGia + " sao)";
        }
        return ten;
    }
}
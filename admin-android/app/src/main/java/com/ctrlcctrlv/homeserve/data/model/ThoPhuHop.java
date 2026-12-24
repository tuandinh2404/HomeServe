package com.ctrlcctrlv.homeserve.data.model;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

public class ThoPhuHop {
    @SerializedName(value = "id", alternate = {"tho_id", "ma_tho", "thoId", "user_id"})
    public int id;

    @SerializedName(value = "ho_ten", alternate = {"ten", "hoTen", "ten_tho"})
    public String hoTen;

    // Server trả "diem_tb" (cột NUMERIC nên là chuỗi, vd "4.0"); Gson tự đọc chuỗi số thành Double.
    @SerializedName(value = "diem_tb", alternate = {"danh_gia", "diem_danh_gia", "so_sao", "diem_trung_binh"})
    public Double danhGia;
    // Các nghề của thợ, vd "Điện, Máy lạnh" (thợ đa năng)
    @SerializedName("ten_nghe")
    public String tenNghe;

    public ThoPhuHop() {
    }

    @NonNull
    @Override
    public String toString() {
        String ten = (hoTen != null && !hoTen.isEmpty()) ? hoTen : ("Thợ #" + id);
        if (danhGia != null) ten += " (" + danhGia + " sao)";
        return tenNghe != null && !tenNghe.isEmpty() ? ten + " · " + tenNghe : ten;
    }
}
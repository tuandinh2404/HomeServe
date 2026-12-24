package com.ctrlcctrlv.homeserve.data.model;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

// Một khu vực trong GET /khu-vuc (công khai).
public class KhuVuc {
    @SerializedName("id") public int id;
    @SerializedName("ten") public String ten;

    // Spinner hiện chữ bằng toString()
    @NonNull
    @Override
    public String toString() {
        return ten == null ? "" : ten;
    }
}

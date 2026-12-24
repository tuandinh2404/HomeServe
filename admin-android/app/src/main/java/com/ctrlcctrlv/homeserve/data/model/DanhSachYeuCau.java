package com.ctrlcctrlv.homeserve.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class DanhSachYeuCau {
    @SerializedName("du_lieu")
    public List<YeuCau> duLieu;

    public int tong;
}
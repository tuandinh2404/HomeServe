package com.ctrlcctrlv.homeserve.data.model;

import com.google.gson.annotations.SerializedName;

// Một bằng cấp / chứng chỉ / giấy phép trong hồ sơ thợ (bảng bang_cap_tho).
// Gửi lên server nguyên đối tượng này trong "bang_cap" của POST /tho/ho-so (Gson bỏ qua ô null).
public class BangCap {
    @SerializedName("loai") public String loai;        // BANG_CAP / CHUNG_CHI / GIAY_PHEP
    @SerializedName("ten") public String ten;
    @SerializedName("noi_cap") public String noiCap;
    @SerializedName("nam_cap") public Integer namCap;
    @SerializedName("anh_url") public String anhUrl;
}

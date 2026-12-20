package com.app.homeserve.data.model;

import com.google.gson.annotations.SerializedName;

// Một hồ sơ thợ trong GET /ho-so-tho (quản trị duyệt) và kết quả POST /tho/ho-so (thợ gửi lại hồ sơ).
// POST /tho/ho-so không trả tên nghề / khu vực / họ tên, nên các trường đó có thể null.
public class HoSoTho {
    @SerializedName("id") public int id;
    @SerializedName("ho_ten") public String hoTen;
    @SerializedName("email") public String email;
    @SerializedName("sdt") public String sdt;
    @SerializedName("ten_nghe") public String tenNghe;
    @SerializedName("ten_khu_vuc") public String tenKhuVuc;
    @SerializedName("kinh_nghiem_nam") public int kinhNghiemNam;
    @SerializedName("chung_chi_url") public String chungChiUrl;
    @SerializedName("giay_to_url") public String giayToUrl;
    @SerializedName("trang_thai_duyet") public String trangThaiDuyet;   // CHO_DUYET / DA_DUYET / TU_CHOI
    @SerializedName("ly_do_tu_choi") public String lyDoTuChoi;
    @SerializedName("tao_luc") public String taoLuc;
}

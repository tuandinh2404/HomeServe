package com.ctrlcctrlv.homeserve.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

// Một hồ sơ thợ: GET /ho-so-tho (quản trị duyệt), GET + POST /tho/ho-so (thợ xem / sửa hồ sơ của mình).
public class HoSoTho {
    @SerializedName("id") public int id;
    @SerializedName("ho_ten") public String hoTen;
    @SerializedName("email") public String email;
    @SerializedName("sdt") public String sdt;
    @SerializedName("ten_nghe") public String tenNghe;          // các nghề nối bằng dấu phẩy, vd "Điện, Máy lạnh"
    @SerializedName("nghe") public List<DanhMuc> nghe;          // thợ đa năng: nhiều nghề
    @SerializedName("khu_vuc_id") public int khuVucId;
    @SerializedName("ten_khu_vuc") public String tenKhuVuc;
    @SerializedName("kinh_nghiem_nam") public int kinhNghiemNam;
    @SerializedName("gioi_thieu") public String gioiThieu;
    @SerializedName("bang_cap") public List<BangCap> bangCap;
    @SerializedName("chung_chi_url") public String chungChiUrl;
    @SerializedName("giay_to_url") public String giayToUrl;     // giấy tờ tùy thân: chỉ quản trị + chính thợ đó thấy
    @SerializedName("trang_thai_duyet") public String trangThaiDuyet;   // CHO_DUYET / DA_DUYET / TU_CHOI
    @SerializedName("ly_do_tu_choi") public String lyDoTuChoi;
    @SerializedName("tao_luc") public String taoLuc;
}

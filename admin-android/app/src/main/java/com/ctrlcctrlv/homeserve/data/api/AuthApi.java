package com.ctrlcctrlv.homeserve.data.api;

import com.ctrlcctrlv.homeserve.data.model.KetQuaDangNhap;
import com.ctrlcctrlv.homeserve.data.model.NguoiDung;
import com.ctrlcctrlv.homeserve.data.model.YeuCauDangNhap;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

// Các API đăng nhập (mục 2 của api.md). Đường dẫn KHÔNG có "/" ở đầu,
// vì BASE_URL đã kết thúc bằng "/".
public interface AuthApi {

    @POST("auth/dang-nhap")
    Call<KetQuaDangNhap> dangNhap(@Body YeuCauDangNhap body);

    // Thợ tự đăng ký: tạo tài khoản THO + hồ sơ CHO_DUYET (1 transaction trên server).
    // { email, mat_khau, ho_ten, sdt, nghe_ids: [..], khu_vuc_id, kinh_nghiem_nam }
    @POST("auth/dang-ky-tho")
    Call<Void> dangKyTho(@Body Map<String, Object> body);

    // Thông tin tài khoản đang đăng nhập (tab Hồ sơ của thợ)
    @GET("auth/toi")
    Call<NguoiDung> toi();
}

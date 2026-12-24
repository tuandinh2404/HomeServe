package com.ctrlcctrlv.homeserve.data.api;

import com.ctrlcctrlv.homeserve.data.model.HoSoTho;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface HoSoThoApi {

    // Quản trị: danh sách hồ sơ theo trạng thái (CHO_DUYET / DA_DUYET / TU_CHOI)
    @GET("ho-so-tho")
    Call<List<HoSoTho>> layDanhSach(@Query("trangThai") String trangThai);

    // Quản trị: { "trang_thai_duyet": "DA_DUYET" | "TU_CHOI", "ly_do_tu_choi"?: "..." }
    @PATCH("ho-so-tho/{id}/duyet")
    Call<HoSoTho> duyet(@Path("id") int id, @Body Map<String, Object> body);

    // Thợ xem hồ sơ của mình (nghề, bằng cấp, trạng thái duyệt...)
    @GET("tho/ho-so")
    Call<HoSoTho> layCuaToi();

    // Thợ gửi lại hồ sơ: { "nghe_ids", "khu_vuc_id", "kinh_nghiem_nam", "gioi_thieu", "giay_to_url", "bang_cap" }
    // → hồ sơ về CHO_DUYET
    @POST("tho/ho-so")
    Call<HoSoTho> guiHoSo(@Body Map<String, Object> body);
}

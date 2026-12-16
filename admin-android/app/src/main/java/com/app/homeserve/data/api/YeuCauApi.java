package com.app.homeserve.data.api;

import com.app.homeserve.data.model.YeuCau;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.Path;

public interface YeuCauApi {

    @GET("tho/toi/viec")
    Call<List<YeuCau>> layViecCuaToi();

    @PATCH("phan-cong/{id}/nhan")
    Call<Void> phanHoiNhanViec(@Path("id") int id, @Body Map<String, Object> body);

    @PATCH("yeu-cau/{id}/trang-thai")
    Call<YeuCau> capNhatTrangThai(@Path("id") int id, @Body Map<String, Object> body);
}
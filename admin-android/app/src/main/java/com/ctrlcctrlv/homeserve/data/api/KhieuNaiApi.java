package com.ctrlcctrlv.homeserve.data.api;

import com.ctrlcctrlv.homeserve.data.model.KhieuNai;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface KhieuNaiApi {

    // trangThai: MOI / DANG_XU_LY / DA_XU_LY
    @GET("khieu-nai")
    Call<List<KhieuNai>> layDanhSach(@Query("trangThai") String trangThai);

    // { "trang_thai": "DANG_XU_LY" | "DA_XU_LY", "quyet_dinh": "..." } (bắt buộc khi DA_XU_LY)
    @PATCH("khieu-nai/{id}/quyet-dinh")
    Call<KhieuNai> quyetDinh(@Path("id") int id, @Body Map<String, Object> body);
}

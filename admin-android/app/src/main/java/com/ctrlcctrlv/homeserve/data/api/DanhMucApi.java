package com.ctrlcctrlv.homeserve.data.api;

import com.ctrlcctrlv.homeserve.data.model.DanhMuc;
import com.ctrlcctrlv.homeserve.data.model.DichVu;
import com.ctrlcctrlv.homeserve.data.model.KhuVuc;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface DanhMucApi {

    @GET("danh-muc-dv")
    Call<List<DanhMuc>> layDanhSach();

    @POST("danh-muc-dv")
    Call<DanhMuc> themDanhMuc(@Body Map<String, Object> body);

    @PATCH("danh-muc-dv/{id}")
    Call<DanhMuc> suaDanhMuc(@Path("id") int id, @Body Map<String, Object> body);

    @DELETE("danh-muc-dv/{id}")
    Call<Void> xoaDanhMuc(@Path("id") int id);

    // Khu vực (công khai): dùng cho form đăng ký thợ / hồ sơ thợ
    @GET("khu-vuc")
    Call<List<KhuVuc>> layKhuVuc();

    // Dịch vụ + bảng giá tham chiếu của 1 danh mục (công khai)
    @GET("dich-vu")
    Call<List<DichVu>> layDichVu(@Query("danhMucId") int danhMucId);

    @GET("dich-vu/{id}/bang-gia")
    Call<DichVu> layBangGia(@Path("id") int id);

    // Quản trị: { danh_muc_id, ten, don_vi, gia_san, gia_tran, mo_ta? }
    @POST("dich-vu")
    Call<DichVu> themDichVu(@Body Map<String, Object> body);

    @PATCH("dich-vu/{id}")
    Call<DichVu> suaDichVu(@Path("id") int id, @Body Map<String, Object> body);

    @DELETE("dich-vu/{id}")
    Call<Void> xoaDichVu(@Path("id") int id);
}
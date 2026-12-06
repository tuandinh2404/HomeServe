package com.app.homeserve.data.api;

import com.app.homeserve.data.model.DanhMuc;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface DanhMucApi {

    @GET("danh-muc-dv")
    Call<List<DanhMuc>> layDanhSach();

    @POST("danh-muc-dv")
    Call<DanhMuc> themDanhMuc(@Body Map<String, Object> body);

    @PATCH("danh-muc-dv/{id}")
    Call<DanhMuc> suaDanhMuc(@Path("id") int id, @Body Map<String, Object> body);

    @DELETE("danh-muc-dv/{id}")
    Call<Void> xoaDanhMuc(@Path("id") int id);
}
package com.ctrlcctrlv.homeserve.data.api;

import com.google.gson.annotations.SerializedName;

import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

// POST /tai-len: gửi nguyên byte ảnh (Content-Type image/jpeg), server trả link https trên Supabase Storage.
public interface TaiLenApi {

    @POST("tai-len")
    Call<KetQua> taiLen(@Body RequestBody anh);

    class KetQua {
        @SerializedName("url") public String url;
    }
}

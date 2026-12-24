package com.ctrlcctrlv.homeserve.data.api;

import com.ctrlcctrlv.homeserve.data.model.BaoGia;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface BaoGiaApi {

    // Quản trị: mặc định server trả các dòng VƯỢT TRẦN và CHƯA xem xét
    @GET("bao-gia-chi-tiet")
    Call<List<BaoGia>> layVuotTran();

    @PATCH("bao-gia-chi-tiet/{id}/xem-xet")
    Call<BaoGia> danhDauDaXemXet(@Path("id") int id);

    // Thợ thêm 1 dòng: { "yeu_cau_id", "dich_vu_id", "hang_muc", "so_luong", "don_gia" }
    // Server tự so với giá trần và trả lại dòng đó kèm "vuot_tran".
    @POST("bao-gia-chi-tiet")
    Call<BaoGia> themDong(@Body Map<String, Object> body);

    // Thợ sửa / xóa 1 dòng khi đơn đang làm và quản trị chưa xem xét dòng đó (409 nếu không)
    @PATCH("bao-gia-chi-tiet/{id}")
    Call<BaoGia> suaDong(@Path("id") int id, @Body Map<String, Object> body);

    @DELETE("bao-gia-chi-tiet/{id}")
    Call<Void> xoaDong(@Path("id") int id);
}

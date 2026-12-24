package com.ctrlcctrlv.homeserve.data.api;

import com.ctrlcctrlv.homeserve.data.model.ChiTietDon;
import com.ctrlcctrlv.homeserve.data.model.DanhSachYeuCau;
import com.ctrlcctrlv.homeserve.data.model.ThoPhuHop;
import com.ctrlcctrlv.homeserve.data.model.ViecTho;
import com.ctrlcctrlv.homeserve.data.model.YeuCau;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface YeuCauApi {

    // Việc của thợ. Server trả phan_cong_id + yeu_cau_id (không có id) nên dùng model ViecTho.
    @GET("tho/toi/viec")
    Call<List<ViecTho>> layViecCuaToi();

    @PATCH("phan-cong/{id}/nhan")
    Call<Void> phanHoiNhanViec(@Path("id") int id, @Body Map<String, Object> body);

    // Chi tiết 1 đơn (thợ được gán xem được): cần dich_vu_id và các dòng báo giá đã gửi
    @GET("yeu-cau/{id}")
    Call<ChiTietDon> layChiTiet(@Path("id") int id);

    @PATCH("yeu-cau/{id}/trang-thai")
    Call<YeuCau> capNhatTrangThai(@Path("id") int id, @Body Map<String, Object> body);

    // Bàn phân việc (Quản trị)
    @GET("yeu-cau")
    Call<DanhSachYeuCau> layYeuCauChoNhan(
            @Query("trangThai") String trangThai,
            @Query("trang") int trang,
            @Query("soLuong") int soLuong
    );

    @GET("yeu-cau/{id}/tho-phu-hop")
    Call<List<ThoPhuHop>> layThoPhuHop(@Path("id") int id);

    @PATCH("yeu-cau/{id}/phan-cong")
    Call<Void> phanCongTho(@Path("id") int id, @Body Map<String, Object> body);
}
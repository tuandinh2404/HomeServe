package com.ctrlcctrlv.homeserve.data.api;

import com.ctrlcctrlv.homeserve.data.model.BaoCao;
import com.ctrlcctrlv.homeserve.data.model.CongNo;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

// Báo cáo + công nợ hoa hồng (chỉ QUAN_TRI). Đường dẫn, dữ liệu, mã lỗi: xem backend/api.md.
// tu, den dạng "yyyy-MM-dd" (giờ Việt Nam). Truyền null thì Retrofit bỏ tham số đó,
// server dùng mặc định (30 ngày gần nhất, top 10).
public interface BaoCaoApi {

    @GET("bao-cao/dich-vu-pho-bien")
    Call<BaoCao.DichVuPhoBien> dichVuPhoBien(@Query("tu") String tu, @Query("den") String den,
                                             @Query("soLuong") Integer soLuong);

    @GET("bao-cao/thoi-gian-phan-hoi")
    Call<BaoCao.ThoiGianPhanHoi> thoiGianPhanHoi(@Query("tu") String tu, @Query("den") String den);

    @GET("bao-cao/tho-bi-khieu-nai")
    Call<BaoCao.ThoBiKhieuNai> thoBiKhieuNai(@Query("tu") String tu, @Query("den") String den,
                                             @Query("soLuong") Integer soLuong);

    // conNo = true: chỉ thợ còn nợ; null: mọi thợ
    @GET("cong-no")
    Call<CongNo.DanhSach> danhSachCongNo(@Query("conNo") Boolean conNo);

    @GET("tho/{id}/cong-no")
    Call<CongNo.ChiTiet> chiTietCongNo(@Path("id") int thoId);

    // Gửi: { "so_tien": 150000, "ghi_chu": "Chuyển khoản 05/12" }. Nộp quá số còn nợ → 409.
    @POST("tho/{id}/nop-hoa-hong")
    Call<CongNo.KetQuaNop> nopHoaHong(@Path("id") int thoId, @Body Map<String, Object> body);
}

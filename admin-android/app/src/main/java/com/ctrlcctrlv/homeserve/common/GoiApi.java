package com.ctrlcctrlv.homeserve.common;

import android.content.Context;
import android.widget.Toast;

import androidx.annotation.NonNull;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// 2 kiểu gọi API lặp lại ở nhiều màn, gom về 1 chỗ:
//   napDanhSach: tải danh sách → đổ vào TheAdapter, StateView tự chuyển đang tải / trống / lỗi.
//   guiLenh:     gửi 1 thao tác (duyệt, đánh dấu, quyết định...) → báo kết quả → chạy tiếp (thường là tải lại).
// conMo: màn còn mở không (Fragment: this::isAdded). Màn đã đóng thì bỏ qua kết quả, tránh crash.
public final class GoiApi {

    public interface ConMo { boolean conMo(); }

    private GoiApi() { }

    // Trả về Call để màn hủy lượt cũ khi người dùng đổi bộ lọc liên tục (lượt cũ về sau không đè lượt mới).
    public static <T> Call<List<T>> napDanhSach(ConMo conMo, Call<List<T>> call, StateView sv,
                                                 TheAdapter<T> adapter, String khiRong) {
        sv.showLoading();
        call.enqueue(new Callback<List<T>>() {
            @Override
            public void onResponse(@NonNull Call<List<T>> c, @NonNull Response<List<T>> res) {
                if (!conMo.conMo()) return;
                if (res.isSuccessful() && res.body() != null) {
                    adapter.setData(res.body());
                    if (res.body().isEmpty()) sv.showEmpty(khiRong);
                    else sv.showContent();
                } else {
                    sv.showError(LoiApiHelper.thongBao(res));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<T>> c, @NonNull Throwable t) {
                if (c.isCanceled() || !conMo.conMo()) return;
                sv.showError(LoiApiHelper.LOI_MANG);
            }
        });
        return call;
    }

    public static <T> void guiLenh(Context context, ConMo conMo, Call<T> call, String khiXong, Runnable sau) {
        Context app = context.getApplicationContext();
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(@NonNull Call<T> c, @NonNull Response<T> res) {
                if (!conMo.conMo()) return;
                if (res.isSuccessful()) {
                    Toast.makeText(app, khiXong, Toast.LENGTH_SHORT).show();
                    sau.run();
                } else {
                    // 409 thường là "người khác vừa xử lý" → vẫn tải lại để thấy dữ liệu mới
                    Toast.makeText(app, LoiApiHelper.thongBao(res), Toast.LENGTH_LONG).show();
                    if (res.code() == 409) sau.run();
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> c, @NonNull Throwable t) {
                if (!conMo.conMo()) return;
                Toast.makeText(app, LoiApiHelper.LOI_MANG, Toast.LENGTH_LONG).show();
            }
        });
    }
}

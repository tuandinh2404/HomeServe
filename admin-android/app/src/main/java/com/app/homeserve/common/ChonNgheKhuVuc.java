package com.app.homeserve.common;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.app.homeserve.data.api.ApiClient;
import com.app.homeserve.data.api.DanhMucApi;
import com.app.homeserve.data.model.DanhMuc;
import com.app.homeserve.data.model.KhuVuc;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Nạp danh sách NGHỀ (= danh mục, GET /danh-muc-dv) và KHU VỰC (GET /khu-vuc) vào 2 Spinner.
// Dùng chung cho form Đăng ký thợ và tab Hồ sơ của thợ.
//   ChonNgheKhuVuc chon = new ChonNgheKhuVuc(context, spNghe, spKhuVuc, loi -> Toast...);
//   chon.ngheId() / chon.khuVucId()   → 0 nếu chưa nạp xong
public class ChonNgheKhuVuc {

    public interface KhiLoi { void bao(String thongBao); }

    private final Spinner spNghe, spKhuVuc;
    private final KhiLoi khiLoi;

    public ChonNgheKhuVuc(Context context, Spinner spNghe, Spinner spKhuVuc, KhiLoi khiLoi) {
        this.spNghe = spNghe;
        this.spKhuVuc = spKhuVuc;
        this.khiLoi = khiLoi;
        DanhMucApi api = ApiClient.get(context).create(DanhMucApi.class);
        api.layDanhSach().enqueue(new Nap<>(context, spNghe));
        api.layKhuVuc().enqueue(new Nap<>(context, spKhuVuc));
    }

    public int ngheId() {
        Object o = spNghe.getSelectedItem();
        return o instanceof DanhMuc ? ((DanhMuc) o).getId() : 0;
    }

    public int khuVucId() {
        Object o = spKhuVuc.getSelectedItem();
        return o instanceof KhuVuc ? ((KhuVuc) o).id : 0;
    }

    // Gọi API xong thì đổ danh sách vào Spinner (Spinner hiện chữ bằng toString() của item)
    private class Nap<T> implements Callback<List<T>> {
        private final Context context;
        private final Spinner spinner;

        Nap(Context context, Spinner spinner) {
            this.context = context;
            this.spinner = spinner;
        }

        @Override
        public void onResponse(@NonNull Call<List<T>> call, @NonNull Response<List<T>> res) {
            if (res.isSuccessful() && res.body() != null) {
                ArrayAdapter<T> a = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, res.body());
                a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinner.setAdapter(a);
            } else {
                khiLoi.bao(LoiApiHelper.thongBao(res));
            }
        }

        @Override
        public void onFailure(@NonNull Call<List<T>> call, @Nullable Throwable t) {
            khiLoi.bao(LoiApiHelper.LOI_MANG);
        }
    }
}

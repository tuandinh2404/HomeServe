package com.ctrlcctrlv.homeserve.common;

import android.content.Context;
import android.view.LayoutInflater;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.DanhMucApi;
import com.ctrlcctrlv.homeserve.data.model.DanhMuc;
import com.ctrlcctrlv.homeserve.data.model.KhuVuc;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Nạp NGHỀ (= danh mục, GET /danh-muc-dv) thành các chip chọn nhiều (thợ đa năng),
// và KHU VỰC (GET /khu-vuc) vào 1 Spinner. Dùng chung cho form Đăng ký thợ và tab Hồ sơ của thợ.
//   ChonNgheKhuVuc chon = new ChonNgheKhuVuc(context, nhomNghe, spKhuVuc, loi -> Toast...);
//   chon.chonSan(ngheIds, khuVucId)   → đánh dấu sẵn lựa chọn cũ (gọi trước hay sau khi nạp xong đều được)
//   chon.ngheIds()                    → các nghề đã chọn, theo THỨ TỰ bấm (nghề đầu = nghề chính)
//   chon.khuVucId()                   → 0 nếu chưa nạp xong
public class ChonNgheKhuVuc {

    public interface KhiLoi { void bao(String thongBao); }

    private final Context context;
    private final ChipGroup nhomNghe;
    private final Spinner spKhuVuc;
    private final KhiLoi khiLoi;
    // LinkedHashSet giữ thứ tự bấm chọn
    private final Set<Integer> daChon = new LinkedHashSet<>();
    private int khuVucChonSan;

    public ChonNgheKhuVuc(Context context, ChipGroup nhomNghe, Spinner spKhuVuc, KhiLoi khiLoi) {
        this.context = context;
        this.nhomNghe = nhomNghe;
        this.spKhuVuc = spKhuVuc;
        this.khiLoi = khiLoi;

        DanhMucApi api = ApiClient.get(context).create(DanhMucApi.class);
        api.layDanhSach().enqueue(new Callback<List<DanhMuc>>() {
            @Override
            public void onResponse(@NonNull Call<List<DanhMuc>> call, @NonNull Response<List<DanhMuc>> res) {
                if (res.isSuccessful() && res.body() != null) taoChip(res.body());
                else khiLoi.bao(LoiApiHelper.thongBao(res));
            }

            @Override
            public void onFailure(@NonNull Call<List<DanhMuc>> call, @NonNull Throwable t) {
                khiLoi.bao(LoiApiHelper.LOI_MANG);
            }
        });
        api.layKhuVuc().enqueue(new Callback<List<KhuVuc>>() {
            @Override
            public void onResponse(@NonNull Call<List<KhuVuc>> call, @NonNull Response<List<KhuVuc>> res) {
                if (!res.isSuccessful() || res.body() == null) {
                    khiLoi.bao(LoiApiHelper.thongBao(res));
                    return;
                }
                ArrayAdapter<KhuVuc> a = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, res.body());
                a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spKhuVuc.setAdapter(a);
                chonKhuVuc();
            }

            @Override
            public void onFailure(@NonNull Call<List<KhuVuc>> call, @Nullable Throwable t) {
                khiLoi.bao(LoiApiHelper.LOI_MANG);
            }
        });
    }

    public void chonSan(List<Integer> ngheIds, int khuVucId) {
        daChon.clear();
        daChon.addAll(ngheIds);
        khuVucChonSan = khuVucId;
        for (int i = 0; i < nhomNghe.getChildCount(); i++) {
            Chip chip = (Chip) nhomNghe.getChildAt(i);
            chip.setChecked(daChon.contains((Integer) chip.getTag()));
        }
        chonKhuVuc();
    }

    public List<Integer> ngheIds() {
        return new ArrayList<>(daChon);
    }

    // Đã nạp xong danh sách nghề + khu vực chưa (chưa xong thì chưa gửi được)
    public boolean daNapXong() {
        return nhomNghe.getChildCount() > 0 && khuVucId() != 0;
    }

    public int khuVucId() {
        Object o = spKhuVuc.getSelectedItem();
        return o instanceof KhuVuc ? ((KhuVuc) o).id : 0;
    }

    private void taoChip(List<DanhMuc> dsNghe) {
        nhomNghe.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(context);
        for (DanhMuc dm : dsNghe) {
            Chip chip = (Chip) inflater.inflate(R.layout.chip_chon, nhomNghe, false);
            chip.setText(dm.getTen());
            chip.setTag(dm.getId());
            chip.setChecked(daChon.contains(dm.getId()));
            chip.setOnCheckedChangeListener((c, chon) -> {
                if (chon) daChon.add(dm.getId());
                else daChon.remove(dm.getId());
            });
            nhomNghe.addView(chip);
        }
    }

    private void chonKhuVuc() {
        if (khuVucChonSan == 0 || spKhuVuc.getAdapter() == null) return;
        for (int i = 0; i < spKhuVuc.getAdapter().getCount(); i++) {
            if (((KhuVuc) spKhuVuc.getAdapter().getItem(i)).id == khuVucChonSan) {
                spKhuVuc.setSelection(i);
                return;
            }
        }
    }
}

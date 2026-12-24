package com.ctrlcctrlv.homeserve.ui.tho.viec;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.HangSo;
import com.ctrlcctrlv.homeserve.common.Phieu;
import com.ctrlcctrlv.homeserve.common.LoiApiHelper;
import com.ctrlcctrlv.homeserve.common.StateView;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.YeuCauApi;
import com.ctrlcctrlv.homeserve.data.model.ViecTho;
import com.ctrlcctrlv.homeserve.data.model.YeuCau;
import com.ctrlcctrlv.homeserve.ui.tho.baogia.TaoBaoGiaActivity;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ViecCuaToiFragment extends Fragment {

    private RecyclerView rvViecCuaToi;
    private StateView stateView;
    private ViecThoAdapter adapter;
    private YeuCauApi yeuCauApi;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tho_viec, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvViecCuaToi = view.findViewById(R.id.rvViecCuaToi);
        stateView = view.findViewById(R.id.state_view);

        yeuCauApi = ApiClient.get(requireContext()).create(YeuCauApi.class);
        adapter = new ViecThoAdapter(this::hienMenuThaoTacViec);

        rvViecCuaToi.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvViecCuaToi.setAdapter(adapter);

        stateView.setOnThuLai(this::taiDanhSachViec);
        taiDanhSachViec();
    }

    private void taiDanhSachViec() {
        stateView.showLoading();

        yeuCauApi.layViecCuaToi().enqueue(new Callback<List<ViecTho>>() {
            @Override
            public void onResponse(@NonNull Call<List<ViecTho>> call, @NonNull Response<List<ViecTho>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    List<ViecTho> ds = response.body();
                    adapter.setData(ds);
                    if (ds.isEmpty()) {
                        stateView.showEmpty("Chưa có công việc nào");
                    } else {
                        stateView.showContent();
                    }
                } else {
                    stateView.showError(LoiApiHelper.thongBao(response));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<ViecTho>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                stateView.showError(LoiApiHelper.LOI_MANG);
            }
        });
    }

    // Chỉ hiện thao tác hợp lệ với trạng thái hiện tại, để không bấm ra lỗi 409 của server.
    //   Chờ thợ nhận → Nhận / Từ chối   (dùng phanCongId)
    //   Đã nhận      → Bắt đầu làm      (dùng yeuCauId)
    //   Còn lại (đang làm, hoàn tất, đã từ chối, đã hủy) → không có thao tác
    private void hienMenuThaoTacViec(ViecTho item) {
        String tieuDe = "Đơn " + Phieu.so(item.yeuCauId).toLowerCase(java.util.Locale.ROOT);   // "Đơn số 000124"

        if (item.choToiTraLoi()) {
            String[] luaChon = {"Nhận việc", "Từ chối việc"};
            new AlertDialog.Builder(requireContext())
                    .setTitle(tieuDe)
                    .setItems(luaChon, (dialog, which) -> {
                        if (which == 0) {
                            chonGioDuKien(item.phanCongId);
                        } else {
                            guiPhanHoiNhanViec(item.phanCongId, false, null);
                        }
                    })
                    .show();
        } else if (item.choBatDau()) {
            new AlertDialog.Builder(requireContext())
                    .setTitle(tieuDe)
                    .setItems(new String[]{"Bắt đầu làm"}, (dialog, which) -> guiBatDauLam(item.yeuCauId))
                    .show();
        } else if (item.dangLam()) {
            new AlertDialog.Builder(requireContext())
                    .setTitle(tieuDe)
                    .setItems(new String[]{"Báo giá"}, (dialog, which) ->
                            startActivity(TaoBaoGiaActivity.taoIntent(requireContext(), item.yeuCauId)))
                    .show();
        } else {
            Toast.makeText(requireContext(), item.trangThaiHienThi(), Toast.LENGTH_SHORT).show();
        }
    }

    // Chọn ngày rồi chọn giờ dự kiến tới nhà khách (theo giờ Việt Nam).
    // Trước đây ô nhập để sẵn chuỗi cố định "2026-12-20T09:00:00+07:00" nên thợ dễ gửi nhầm ngày cũ.
    private void chonGioDuKien(int phanCongId) {
        Calendar bayGio = Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        bayGio.add(Calendar.HOUR_OF_DAY, 1);

        DatePickerDialog chonNgay = new DatePickerDialog(requireContext(), (dp, nam, thang, ngay) ->
                new TimePickerDialog(requireContext(), (tp, gio, phut) -> {
                    // thang của DatePicker tính từ 0 nên +1. Giờ thợ chọn là giờ Việt Nam → gắn +07:00.
                    String thoiGian = String.format(Locale.US, "%04d-%02d-%02dT%02d:%02d:00+07:00",
                            nam, thang + 1, ngay, gio, phut);
                    guiPhanHoiNhanViec(phanCongId, true, thoiGian);
                }, bayGio.get(Calendar.HOUR_OF_DAY), bayGio.get(Calendar.MINUTE), true).show(),
                bayGio.get(Calendar.YEAR), bayGio.get(Calendar.MONTH), bayGio.get(Calendar.DAY_OF_MONTH));
        chonNgay.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        chonNgay.setTitle("Ngày dự kiến tới");
        chonNgay.show();
    }

    private void guiPhanHoiNhanViec(int phanCongId, boolean chapNhan, @Nullable String thoiGianDuKien) {
        Map<String, Object> body = new HashMap<>();
        body.put("chap_nhan", chapNhan);
        if (chapNhan && thoiGianDuKien != null) {
            body.put("thoi_gian_du_kien_toi", thoiGianDuKien);
        }

        yeuCauApi.phanHoiNhanViec(phanCongId, body).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(
                            requireContext(),
                            chapNhan ? "Đã nhận việc" : "Đã từ chối việc",
                            Toast.LENGTH_SHORT
                    ).show();
                    taiDanhSachViec();
                } else {
                    Toast.makeText(requireContext(), LoiApiHelper.thongBao(response), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), LoiApiHelper.LOI_MANG, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void guiBatDauLam(int yeuCauId) {
        Map<String, Object> body = new HashMap<>();
        body.put("trang_thai", HangSo.TrangThaiYeuCau.DANG_LAM);

        yeuCauApi.capNhatTrangThai(yeuCauId, body).enqueue(new Callback<YeuCau>() {
            @Override
            public void onResponse(@NonNull Call<YeuCau> call, @NonNull Response<YeuCau> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Đã chuyển sang đang làm", Toast.LENGTH_SHORT).show();
                    taiDanhSachViec();
                } else {
                    Toast.makeText(requireContext(), LoiApiHelper.thongBao(response), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<YeuCau> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), LoiApiHelper.LOI_MANG, Toast.LENGTH_SHORT).show();
            }
        });
    }
}

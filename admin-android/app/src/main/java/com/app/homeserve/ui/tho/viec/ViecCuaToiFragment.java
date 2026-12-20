package com.app.homeserve.ui.tho.viec;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.app.homeserve.R;
import com.app.homeserve.common.LoiApiHelper;
import com.app.homeserve.common.StateView;
import com.app.homeserve.data.api.ApiClient;
import com.app.homeserve.data.api.YeuCauApi;
import com.app.homeserve.data.model.YeuCau;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

        if (stateView != null) {
            stateView.setOnThuLai(this::taiDanhSachViec);
        }

        taiDanhSachViec();
    }

    private void taiDanhSachViec() {
        if (stateView != null) stateView.showLoading();

        yeuCauApi.layViecCuaToi().enqueue(new Callback<List<YeuCau>>() {
            @Override
            public void onResponse(@NonNull Call<List<YeuCau>> call, @NonNull Response<List<YeuCau>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    List<YeuCau> ds = response.body();
                    adapter.setData(ds);
                    if (stateView != null) {
                        if (ds.isEmpty()) {
                            stateView.showEmpty("Chưa có công việc nào");
                        } else {
                            stateView.showContent();
                        }
                    }
                } else {
                    if (stateView != null) {
                        stateView.showError(LoiApiHelper.thongBao(response));
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<YeuCau>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                if (stateView != null) {
                    stateView.showError(LoiApiHelper.LOI_MANG);
                }
            }
        });
    }

    private void hienMenuThaoTacViec(YeuCau item) {
        String[] luaChon = {"Nhận việc (nhập giờ tới)", "Từ chối việc", "Bắt đầu làm"};

        new AlertDialog.Builder(requireContext())
                .setTitle("Đơn #" + item.id + " - " + (item.tenDichVu != null ? item.tenDichVu : ""))
                .setItems(luaChon, (dialog, which) -> {
                    if (which == 0) {
                        hienDialogNhapGioDuKien(item.id);
                    } else if (which == 1) {
                        guiPhanHoiNhanViec(item.id, false, null);
                    } else if (which == 2) {
                        guiBatDauLam(item.id);
                    }
                })
                .show();
    }

    private void hienDialogNhapGioDuKien(int id) {
        EditText edtGio = new EditText(requireContext());
        edtGio.setHint("VD: 2026-12-20T09:00:00+07:00");
        edtGio.setText("2026-12-20T09:00:00+07:00");

        new AlertDialog.Builder(requireContext())
                .setTitle("Thời gian dự kiến tới")
                .setView(edtGio)
                .setPositiveButton("Nhận việc", (dialog, which) -> {
                    String thoiGian = edtGio.getText().toString().trim();
                    if (TextUtils.isEmpty(thoiGian)) {
                        Toast.makeText(requireContext(), "Cần nhập thời gian dự kiến tới", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    guiPhanHoiNhanViec(id, true, thoiGian);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void guiPhanHoiNhanViec(int id, boolean chapNhan, @Nullable String thoiGianDuKien) {
        Map<String, Object> body = new HashMap<>();
        body.put("chap_nhan", chapNhan);
        if (chapNhan && thoiGianDuKien != null) {
            body.put("thoi_gian_du_kien_toi", thoiGianDuKien);
        }

        yeuCauApi.phanHoiNhanViec(id, body).enqueue(new Callback<Void>() {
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

    private void guiBatDauLam(int id) {
        Map<String, Object> body = new HashMap<>();
        body.put("trang_thai", "DANG_LAM");

        yeuCauApi.capNhatTrangThai(id, body).enqueue(new Callback<YeuCau>() {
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
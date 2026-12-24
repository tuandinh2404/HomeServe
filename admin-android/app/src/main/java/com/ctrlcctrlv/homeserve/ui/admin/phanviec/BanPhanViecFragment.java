package com.ctrlcctrlv.homeserve.ui.admin.phanviec;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.LoiApiHelper;
import com.ctrlcctrlv.homeserve.common.StateView;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.YeuCauApi;
import com.ctrlcctrlv.homeserve.data.model.DanhSachYeuCau;
import com.ctrlcctrlv.homeserve.data.model.ThoPhuHop;
import com.ctrlcctrlv.homeserve.data.model.YeuCau;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BanPhanViecFragment extends Fragment {

    private RecyclerView recyclerView;
    private StateView stateView;
    private YeuCauAdapter adapter;
    private List<YeuCau> danhSachYeuCau;
    private YeuCauApi yeuCauApi;

    public BanPhanViecFragment() {
        super(R.layout.fragment_admin_phanviec);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.recyclerViewYeuCau);
        stateView = view.findViewById(R.id.state_view);

        yeuCauApi = ApiClient.get(requireContext()).create(YeuCauApi.class);
        danhSachYeuCau = new ArrayList<>();

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new YeuCauAdapter(danhSachYeuCau, this::moDialogPhanCong);
        recyclerView.setAdapter(adapter);

        if (stateView != null) {
            stateView.setOnThuLai(this::taiDanhSachYeuCau);
        }

        taiDanhSachYeuCau();
    }

    private void taiDanhSachYeuCau() {
        if (stateView != null) stateView.showLoading();

        yeuCauApi.layYeuCauChoNhan("CHO_NHAN", 1, 20).enqueue(new Callback<DanhSachYeuCau>() {
            @Override
            public void onResponse(@NonNull Call<DanhSachYeuCau> call, @NonNull Response<DanhSachYeuCau> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    List<YeuCau> ds = response.body().duLieu;
                    danhSachYeuCau.clear();
                    if (ds != null) {
                        danhSachYeuCau.addAll(ds);
                    }
                    adapter.notifyDataSetChanged();

                    if (stateView != null) {
                        if (danhSachYeuCau.isEmpty()) {
                            stateView.showEmpty("Không có yêu cầu nào đang chờ nhận");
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
            public void onFailure(@NonNull Call<DanhSachYeuCau> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                if (stateView != null) {
                    stateView.showError(LoiApiHelper.LOI_MANG);
                }
            }
        });
    }

    private void moDialogPhanCong(YeuCau yeuCau) {
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(requireContext());   // khung hộp thoại Material 3
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_phan_cong, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        TextView tvChiTiet = dialogView.findViewById(R.id.tvChiTietSuaChua);
        Spinner spinnerTho = dialogView.findViewById(R.id.spinnerTho);
        Button btnHuy = dialogView.findViewById(R.id.btnHuy);
        Button btnGiaoViec = dialogView.findViewById(R.id.btnGiaoViec);

        String tenDv = yeuCau.tenDichVu != null ? yeuCau.tenDichVu : ("Yêu cầu #" + yeuCau.id);
        String diaChi = yeuCau.diaChi != null ? yeuCau.diaChi : "";
        tvChiTiet.setText(tenDv + " - " + diaChi);

        List<ThoPhuHop> danhSachTho = new ArrayList<>();
        ArrayAdapter<ThoPhuHop> spinnerAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_dropdown_item, danhSachTho);
        spinnerTho.setAdapter(spinnerAdapter);

        btnGiaoViec.setEnabled(false);
        btnHuy.setOnClickListener(v -> dialog.dismiss());

        yeuCauApi.layThoPhuHop(yeuCau.id).enqueue(new Callback<List<ThoPhuHop>>() {
            @Override
            public void onResponse(@NonNull Call<List<ThoPhuHop>> call, @NonNull Response<List<ThoPhuHop>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    danhSachTho.clear();
                    danhSachTho.addAll(response.body());
                    spinnerAdapter.notifyDataSetChanged();

                    if (danhSachTho.isEmpty()) {
                        Toast.makeText(requireContext(), "Chưa có thợ phù hợp", Toast.LENGTH_SHORT).show();
                    } else {
                        btnGiaoViec.setEnabled(true);
                    }
                } else {
                    Toast.makeText(requireContext(), LoiApiHelper.thongBao(response), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<ThoPhuHop>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), LoiApiHelper.LOI_MANG, Toast.LENGTH_SHORT).show();
            }
        });

        btnGiaoViec.setOnClickListener(v -> {
            ThoPhuHop thoDuocChon = (ThoPhuHop) spinnerTho.getSelectedItem();
            if (thoDuocChon == null) {
                Toast.makeText(requireContext(), "Vui lòng chọn thợ", Toast.LENGTH_SHORT).show();
                return;
            }
            // Khóa nút trong lúc gửi: bấm 2 lần sẽ gửi 2 lượt giao và lượt sau bị server báo 409
            btnGiaoViec.setEnabled(false);
            guiPhanCongTho(yeuCau.id, thoDuocChon.id, dialog, btnGiaoViec);
        });

        dialog.show();
    }

    private void guiPhanCongTho(int yeuCauId, int thoId, AlertDialog dialog, Button btnGiaoViec) {
        Map<String, Object> body = new HashMap<>();
        body.put("tho_id", thoId);

        yeuCauApi.phanCongTho(yeuCauId, body).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Đã phân công thợ thành công", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                    taiDanhSachYeuCau();
                } else {
                    btnGiaoViec.setEnabled(true);
                    Toast.makeText(requireContext(), LoiApiHelper.thongBao(response), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                btnGiaoViec.setEnabled(true);
                Toast.makeText(requireContext(), LoiApiHelper.LOI_MANG, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
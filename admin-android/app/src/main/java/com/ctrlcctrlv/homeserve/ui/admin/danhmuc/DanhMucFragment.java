package com.ctrlcctrlv.homeserve.ui.admin.danhmuc;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.LoiApiHelper;
import com.ctrlcctrlv.homeserve.common.StateView;
import com.ctrlcctrlv.homeserve.common.XacNhanDialog;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.DanhMucApi;
import com.ctrlcctrlv.homeserve.data.model.DanhMuc;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DanhMucFragment extends Fragment implements DanhMucAdapter.Listener {

    private RecyclerView rvDanhMuc;
    private View btnThem;
    private StateView stateView;
    private DanhMucAdapter adapter;
    private DanhMucApi danhMucApi;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin_danhmuc, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvDanhMuc = view.findViewById(R.id.rv_danh_muc);
        btnThem = view.findViewById(R.id.btn_them_danh_muc);
        stateView = view.findViewById(R.id.state_view);

        danhMucApi = ApiClient.get(requireContext()).create(DanhMucApi.class);
        adapter = new DanhMucAdapter(this);

        rvDanhMuc.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvDanhMuc.setAdapter(adapter);

        if (stateView != null) {
            stateView.setOnThuLai(this::taiDanhSach);
        }

        if (btnThem != null) {
            btnThem.setOnClickListener(v -> hienDialogNhapTen(null));
        }

        taiDanhSach();
    }

    private void taiDanhSach() {
        if (stateView != null) stateView.showLoading();

        danhMucApi.layDanhSach().enqueue(new Callback<List<DanhMuc>>() {
            @Override
            public void onResponse(@NonNull Call<List<DanhMuc>> call, @NonNull Response<List<DanhMuc>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    List<DanhMuc> ds = response.body();
                    adapter.submitList(ds);
                    if (stateView != null) {
                        if (ds.isEmpty()) {
                            stateView.showEmpty("Chưa có danh mục nào");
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
            public void onFailure(@NonNull Call<List<DanhMuc>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                if (stateView != null) {
                    stateView.showError(LoiApiHelper.LOI_MANG);
                }
            }
        });
    }

    private void hienDialogNhapTen(@Nullable DanhMuc itemSua) {
        EditText edtTen = new EditText(requireContext());
        edtTen.setHint("Nhập tên danh mục");
        if (itemSua != null) {
            edtTen.setText(itemSua.getTen());
            edtTen.setSelection(edtTen.getText().length());
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(itemSua == null ? "Thêm danh mục" : "Sửa tên danh mục")
                .setView(edtTen)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String tenMoi = edtTen.getText().toString().trim();
                    if (TextUtils.isEmpty(tenMoi)) {
                        Toast.makeText(requireContext(), "Tên danh mục không được để trống", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Map<String, Object> body = new HashMap<>();
                    body.put("ten", tenMoi);

                    if (itemSua == null) {
                        goiThemDanhMuc(body);
                    } else {
                        goiSuaDanhMuc(itemSua.getId(), body);
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void goiThemDanhMuc(Map<String, Object> body) {
        danhMucApi.themDanhMuc(body).enqueue(new Callback<DanhMuc>() {
            @Override
            public void onResponse(@NonNull Call<DanhMuc> call, @NonNull Response<DanhMuc> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Đã thêm danh mục", Toast.LENGTH_SHORT).show();
                    taiDanhSach();
                } else {
                    Toast.makeText(requireContext(), LoiApiHelper.thongBao(response), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<DanhMuc> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), LoiApiHelper.LOI_MANG, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void goiSuaDanhMuc(int id, Map<String, Object> body) {
        danhMucApi.suaDanhMuc(id, body).enqueue(new Callback<DanhMuc>() {
            @Override
            public void onResponse(@NonNull Call<DanhMuc> call, @NonNull Response<DanhMuc> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Đã cập nhật danh mục", Toast.LENGTH_SHORT).show();
                    taiDanhSach();
                } else {
                    Toast.makeText(requireContext(), LoiApiHelper.thongBao(response), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<DanhMuc> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), LoiApiHelper.LOI_MANG, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onSua(DanhMuc item) {
        hienDialogNhapTen(item);
    }

    // Bấm 1 danh mục → dịch vụ + bảng giá của danh mục đó. Quay về thì tải lại (số dịch vụ có thể đã đổi).
    private final ActivityResultLauncher<Intent> moDichVu = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), kq -> {
                if (getView() != null) taiDanhSach();
            });

    @Override
    public void onMo(DanhMuc item) {
        moDichVu.launch(DichVuListActivity.taoIntent(requireContext(), item.getId(), item.getTen()));
    }

    @Override
    public void onXoa(DanhMuc item) {
        XacNhanDialog.hoiXoa(
                requireContext(),
                "danh mục " + item.getTen(),
                () -> goiXoaDanhMuc(item.getId())
        );
    }

    private void goiXoaDanhMuc(int id) {
        danhMucApi.xoaDanhMuc(id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Đã xóa danh mục", Toast.LENGTH_SHORT).show();
                    taiDanhSach();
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
}
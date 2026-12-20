package com.app.homeserve.ui.tho.hoso;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.app.homeserve.R;
import com.app.homeserve.common.ChonNgheKhuVuc;
import com.app.homeserve.common.HangSo;
import com.app.homeserve.common.LoiApiHelper;
import com.app.homeserve.common.StateView;
import com.app.homeserve.common.XacNhanDialog;
import com.app.homeserve.data.api.ApiClient;
import com.app.homeserve.data.api.AuthApi;
import com.app.homeserve.data.api.HoSoThoApi;
import com.app.homeserve.data.model.HoSoTho;
import com.app.homeserve.data.model.NguoiDung;
import com.google.android.material.textfield.TextInputLayout;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Tab Hồ sơ của thợ.
//  - Tài khoản: họ tên, email, SĐT (GET /auth/toi).
//  - Gửi lại hồ sơ nhận việc (nghề, khu vực, kinh nghiệm) → POST /tho/ho-so → hồ sơ về Chờ duyệt.
// Server chưa có API cho thợ tự xem hồ sơ hiện tại, nên trạng thái duyệt chỉ hiện sau khi gửi.
public class HoSoFragment extends Fragment {

    private static final int KINH_NGHIEM_TOI_DA = 60;   // giống server khi đăng ký thợ

    private StateView stateView;
    private TextView tvHoTen, tvLienHe, tvTrangThai;
    private TextInputLayout tilKinhNghiem;
    private Button btnGui;
    private ChonNgheKhuVuc chon;

    public HoSoFragment() {
        super(R.layout.fragment_tho_hoso);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        stateView = view.findViewById(R.id.state_view);
        tvHoTen = view.findViewById(R.id.tv_ho_ten);
        tvLienHe = view.findViewById(R.id.tv_lien_he);
        tvTrangThai = view.findViewById(R.id.tv_trang_thai);
        tilKinhNghiem = view.findViewById(R.id.til_kinh_nghiem);
        btnGui = view.findViewById(R.id.btn_gui);

        stateView.setOnThuLai(this::taiTaiKhoan);
        chon = new ChonNgheKhuVuc(requireContext(), view.findViewById(R.id.sp_nghe), view.findViewById(R.id.sp_khu_vuc),
                loi -> { if (isAdded()) Toast.makeText(requireContext(), loi, Toast.LENGTH_SHORT).show(); });
        btnGui.setOnClickListener(v -> hoiGui());

        taiTaiKhoan();
    }

    private void taiTaiKhoan() {
        stateView.showLoading();
        ApiClient.get(requireContext()).create(AuthApi.class).toi().enqueue(new Callback<NguoiDung>() {
            @Override
            public void onResponse(@NonNull Call<NguoiDung> call, @NonNull Response<NguoiDung> res) {
                if (!isAdded()) return;
                if (res.isSuccessful() && res.body() != null) {
                    NguoiDung nd = res.body();
                    tvHoTen.setText(nd.hoTen);
                    tvLienHe.setText(nd.email + (nd.sdt != null ? " · " + nd.sdt : ""));
                    stateView.showContent();
                } else {
                    stateView.showError(LoiApiHelper.thongBao(res));
                }
            }

            @Override
            public void onFailure(@NonNull Call<NguoiDung> call, @NonNull Throwable t) {
                if (isAdded()) stateView.showError(LoiApiHelper.LOI_MANG);
            }
        });
    }

    private void hoiGui() {
        tilKinhNghiem.setError(null);
        String chu = tilKinhNghiem.getEditText() == null ? "" : tilKinhNghiem.getEditText().getText().toString().trim();
        int kinhNghiem;
        try {
            kinhNghiem = chu.isEmpty() ? 0 : Integer.parseInt(chu);
        } catch (NumberFormatException e) {
            kinhNghiem = -1;
        }
        if (kinhNghiem < 0 || kinhNghiem > KINH_NGHIEM_TOI_DA) {
            tilKinhNghiem.setError("Từ 0 đến " + KINH_NGHIEM_TOI_DA + " năm");
            return;
        }
        if (chon.ngheId() == 0 || chon.khuVucId() == 0) {
            Toast.makeText(requireContext(), "Chờ tải xong danh sách nghề và khu vực", Toast.LENGTH_SHORT).show();
            return;
        }
        final int kn = kinhNghiem;
        XacNhanDialog.hoi(requireContext(), "Gửi lại hồ sơ?",
                "Hồ sơ sẽ chờ quản trị duyệt lại. Trong lúc chờ, bạn chưa được giao việc mới.", "Gửi", () -> gui(kn));
    }

    private void gui(int kinhNghiem) {
        Map<String, Object> body = new HashMap<>();
        body.put("nghe_id", chon.ngheId());
        body.put("khu_vuc_id", chon.khuVucId());
        body.put("kinh_nghiem_nam", kinhNghiem);

        btnGui.setEnabled(false);
        ApiClient.get(requireContext()).create(HoSoThoApi.class).guiHoSo(body).enqueue(new Callback<HoSoTho>() {
            @Override
            public void onResponse(@NonNull Call<HoSoTho> call, @NonNull Response<HoSoTho> res) {
                if (!isAdded()) return;
                btnGui.setEnabled(true);
                if (res.isSuccessful() && res.body() != null) {
                    tvTrangThai.setText("Trạng thái: " + HangSo.tenHienThi(res.body().trangThaiDuyet));
                    tvTrangThai.setVisibility(View.VISIBLE);
                    Toast.makeText(requireContext(), "Đã gửi hồ sơ, chờ quản trị duyệt", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(requireContext(), LoiApiHelper.thongBao(res), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<HoSoTho> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                btnGui.setEnabled(true);
                Toast.makeText(requireContext(), LoiApiHelper.LOI_MANG, Toast.LENGTH_LONG).show();
            }
        });
    }
}

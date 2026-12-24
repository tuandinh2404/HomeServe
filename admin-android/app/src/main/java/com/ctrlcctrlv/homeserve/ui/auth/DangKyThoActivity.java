package com.ctrlcctrlv.homeserve.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.ChonNgheKhuVuc;
import com.ctrlcctrlv.homeserve.common.LoiApiHelper;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.AuthApi;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Thợ tự đăng ký (mở từ màn đăng nhập) → POST /auth/dang-ky-tho.
// Server tạo tài khoản THO + hồ sơ Chờ duyệt trong 1 transaction. Thợ đăng nhập được ngay,
// nhưng chỉ được giao việc sau khi quản trị duyệt (Duyệt → Hồ sơ thợ).
// Đăng ký xong: quay về màn đăng nhập, điền sẵn email (EXTRA_EMAIL).
public class DangKyThoActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "email";

    // Giống luật trên server (auth.ts), để báo lỗi ngay trên máy
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern SDT = Pattern.compile("^0\\d{9,10}$");
    private static final int MAT_KHAU_TOI_THIEU = 6;
    private static final int KINH_NGHIEM_TOI_DA = 60;

    private TextInputLayout tilHoTen, tilEmail, tilSdt, tilMatKhau, tilKinhNghiem;
    private ChonNgheKhuVuc chon;
    private Button btnGui;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dang_ky_tho);
        ((MaterialToolbar) findViewById(R.id.thanh_tieu_de)).setNavigationOnClickListener(v -> finish());

        tilHoTen = findViewById(R.id.til_ho_ten);
        tilEmail = findViewById(R.id.til_email);
        tilSdt = findViewById(R.id.til_sdt);
        tilMatKhau = findViewById(R.id.til_mat_khau);
        tilKinhNghiem = findViewById(R.id.til_kinh_nghiem);
        btnGui = findViewById(R.id.btn_gui);
        chon = new ChonNgheKhuVuc(this, findViewById(R.id.nhom_nghe), findViewById(R.id.sp_khu_vuc),
                loi -> Toast.makeText(this, loi, Toast.LENGTH_SHORT).show());

        btnGui.setOnClickListener(v -> gui());
    }

    private void gui() {
        for (TextInputLayout til : new TextInputLayout[]{tilHoTen, tilEmail, tilSdt, tilMatKhau, tilKinhNghiem}) {
            til.setError(null);
        }
        String hoTen = chu(tilHoTen);
        String email = chu(tilEmail).toLowerCase(Locale.ROOT);
        String sdt = chu(tilSdt);
        String matKhau = tilMatKhau.getEditText() == null ? "" : tilMatKhau.getEditText().getText().toString();
        String knChu = chu(tilKinhNghiem);
        int kinhNghiem = knChu.isEmpty() ? 0 : Integer.parseInt(knChu);   // ô chỉ nhận số, tối đa 2 chữ số

        boolean dung = true;
        if (hoTen.isEmpty()) { tilHoTen.setError("Nhập họ tên"); dung = false; }
        if (!EMAIL.matcher(email).matches()) { tilEmail.setError("Email không đúng định dạng"); dung = false; }
        if (!SDT.matcher(sdt).matches()) { tilSdt.setError("10–11 số, bắt đầu bằng 0"); dung = false; }
        if (matKhau.length() < MAT_KHAU_TOI_THIEU) { tilMatKhau.setError("Ít nhất " + MAT_KHAU_TOI_THIEU + " ký tự"); dung = false; }
        if (kinhNghiem > KINH_NGHIEM_TOI_DA) { tilKinhNghiem.setError("Từ 0 đến " + KINH_NGHIEM_TOI_DA + " năm"); dung = false; }
        if (!dung) return;
        if (!chon.daNapXong()) {
            Toast.makeText(this, "Chờ tải xong danh sách nghề và khu vực", Toast.LENGTH_SHORT).show();
            return;
        }
        if (chon.ngheIds().isEmpty()) {
            Toast.makeText(this, "Chọn ít nhất 1 nghề", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> body = new HashMap<>();
        body.put("ho_ten", hoTen);
        body.put("email", email);
        body.put("sdt", sdt);
        body.put("mat_khau", matKhau);
        body.put("nghe_ids", chon.ngheIds());   // thợ đa năng: nhiều nghề, nghề bấm đầu tiên là nghề chính
        body.put("khu_vuc_id", chon.khuVucId());
        body.put("kinh_nghiem_nam", kinhNghiem);

        btnGui.setEnabled(false);
        ApiClient.get(this).create(AuthApi.class).dangKyTho(body).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> res) {
                if (isFinishing()) return;
                btnGui.setEnabled(true);
                if (res.isSuccessful()) {
                    Toast.makeText(DangKyThoActivity.this,
                            "Đã gửi hồ sơ. Đăng nhập được ngay, chờ quản trị duyệt để nhận việc", Toast.LENGTH_LONG).show();
                    setResult(RESULT_OK, new Intent().putExtra(EXTRA_EMAIL, email));
                    finish();
                    return;
                }
                // Server báo đúng ô sai qua "truong"
                LoiApiHelper.Loi loi = LoiApiHelper.doc(res);
                if ("ho_ten".equals(loi.truong)) tilHoTen.setError(loi.thongBao);
                else if ("email".equals(loi.truong)) tilEmail.setError(loi.thongBao);
                else if ("sdt".equals(loi.truong)) tilSdt.setError(loi.thongBao);
                else if ("mat_khau".equals(loi.truong)) tilMatKhau.setError(loi.thongBao);
                else if ("kinh_nghiem_nam".equals(loi.truong)) tilKinhNghiem.setError(loi.thongBao);
                else Toast.makeText(DangKyThoActivity.this, loi.thongBao, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (isFinishing()) return;
                btnGui.setEnabled(true);
                Toast.makeText(DangKyThoActivity.this, LoiApiHelper.LOI_MANG, Toast.LENGTH_LONG).show();
            }
        });
    }

    private static String chu(TextInputLayout til) {
        return til.getEditText() == null ? "" : til.getEditText().getText().toString().trim();
    }
}

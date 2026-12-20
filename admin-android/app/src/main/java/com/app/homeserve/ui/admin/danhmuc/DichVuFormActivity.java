package com.app.homeserve.ui.admin.danhmuc;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.app.homeserve.R;
import com.app.homeserve.common.LoiApiHelper;
import com.app.homeserve.common.TienTe;
import com.app.homeserve.data.api.ApiClient;
import com.app.homeserve.data.api.DanhMucApi;
import com.app.homeserve.data.model.DichVu;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Thêm / sửa 1 dịch vụ và bảng giá tham chiếu. Form kiểm tra đủ trước khi gửi
// (yêu cầu của môn): tên, đơn vị bắt buộc; giá sàn > 0; giá trần ≥ giá sàn.
// Lưu xong: setResult(RESULT_OK) để danh sách tải lại.
public class DichVuFormActivity extends AppCompatActivity {

    private static final String EXTRA_DANH_MUC_ID = "danh_muc_id";
    private static final String EXTRA_DICH_VU = "dich_vu";
    private static final long SO_NGUYEN_TOI_DA = 2147483647L;

    public static Intent taoIntentThem(Context context, int danhMucId) {
        return new Intent(context, DichVuFormActivity.class).putExtra(EXTRA_DANH_MUC_ID, danhMucId);
    }

    public static Intent taoIntentSua(Context context, DichVu dv) {
        return new Intent(context, DichVuFormActivity.class).putExtra(EXTRA_DICH_VU, dv);
    }

    private DichVu dangSua;   // null = thêm mới
    private int danhMucId;
    private TextInputLayout tilTen, tilDonVi, tilGiaSan, tilGiaTran, tilMoTa;
    private Button btnLuu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dich_vu_form);
        dangSua = (DichVu) getIntent().getSerializableExtra(EXTRA_DICH_VU);
        danhMucId = dangSua != null ? dangSua.danhMucId : getIntent().getIntExtra(EXTRA_DANH_MUC_ID, 0);

        MaterialToolbar thanhTieuDe = findViewById(R.id.thanh_tieu_de);
        thanhTieuDe.setTitle(dangSua == null ? "Thêm dịch vụ" : "Sửa dịch vụ");
        thanhTieuDe.setNavigationOnClickListener(v -> finish());

        tilTen = findViewById(R.id.til_ten);
        tilDonVi = findViewById(R.id.til_don_vi);
        tilGiaSan = findViewById(R.id.til_gia_san);
        tilGiaTran = findViewById(R.id.til_gia_tran);
        tilMoTa = findViewById(R.id.til_mo_ta);
        btnLuu = findViewById(R.id.btn_luu);

        if (dangSua != null && savedInstanceState == null) {
            datChu(tilTen, dangSua.ten);
            datChu(tilDonVi, dangSua.donVi);
            datChu(tilGiaSan, String.valueOf(dangSua.giaSan));
            datChu(tilGiaTran, String.valueOf(dangSua.giaTran));
            datChu(tilMoTa, dangSua.moTa);
        }
        btnLuu.setOnClickListener(v -> luu());
    }

    private void luu() {
        for (TextInputLayout til : new TextInputLayout[]{tilTen, tilDonVi, tilGiaSan, tilGiaTran}) til.setError(null);
        String ten = chu(tilTen);
        String donVi = chu(tilDonVi);
        String moTa = chu(tilMoTa);
        Long giaSan = TienTe.doc(chu(tilGiaSan));
        Long giaTran = TienTe.doc(chu(tilGiaTran));

        boolean dung = true;
        if (ten.isEmpty()) { tilTen.setError("Nhập tên dịch vụ"); dung = false; }
        if (donVi.isEmpty()) { tilDonVi.setError("Nhập đơn vị"); dung = false; }
        if (giaSan == null || giaSan <= 0 || giaSan > SO_NGUYEN_TOI_DA) { tilGiaSan.setError("Giá sàn > 0"); dung = false; }
        if (giaTran == null || giaTran > SO_NGUYEN_TOI_DA) { tilGiaTran.setError("Nhập giá trần"); dung = false; }
        else if (giaSan != null && giaTran < giaSan) { tilGiaTran.setError("Giá trần phải ≥ giá sàn"); dung = false; }
        if (!dung) return;

        Map<String, Object> body = new HashMap<>();
        body.put("ten", ten);
        body.put("don_vi", donVi);
        body.put("gia_san", giaSan);
        body.put("gia_tran", giaTran);
        body.put("mo_ta", moTa.isEmpty() ? null : moTa);
        DanhMucApi api = ApiClient.get(this).create(DanhMucApi.class);
        Call<DichVu> call;
        if (dangSua == null) {
            body.put("danh_muc_id", danhMucId);
            call = api.themDichVu(body);
        } else {
            call = api.suaDichVu(dangSua.id, body);
        }

        btnLuu.setEnabled(false);
        call.enqueue(new Callback<DichVu>() {
            @Override
            public void onResponse(@NonNull Call<DichVu> c, @NonNull Response<DichVu> res) {
                if (isFinishing()) return;
                btnLuu.setEnabled(true);
                if (res.isSuccessful()) {
                    Toast.makeText(DichVuFormActivity.this, "Đã lưu " + ten, Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                    return;
                }
                LoiApiHelper.Loi loi = LoiApiHelper.doc(res);
                if ("ten".equals(loi.truong)) tilTen.setError(loi.thongBao);
                else if ("don_vi".equals(loi.truong)) tilDonVi.setError(loi.thongBao);
                else if ("gia_san".equals(loi.truong)) tilGiaSan.setError(loi.thongBao);
                else if ("gia_tran".equals(loi.truong)) tilGiaTran.setError(loi.thongBao);
                else Toast.makeText(DichVuFormActivity.this, loi.thongBao, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(@NonNull Call<DichVu> c, @NonNull Throwable t) {
                if (isFinishing()) return;
                btnLuu.setEnabled(true);
                Toast.makeText(DichVuFormActivity.this, LoiApiHelper.LOI_MANG, Toast.LENGTH_LONG).show();
            }
        });
    }

    private static String chu(TextInputLayout til) {
        return til.getEditText() == null ? "" : til.getEditText().getText().toString().trim();
    }

    private static void datChu(TextInputLayout til, String chu) {
        if (til.getEditText() != null && chu != null) til.getEditText().setText(chu);
    }
}

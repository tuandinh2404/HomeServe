package com.ctrlcctrlv.homeserve.ui.admin.danhmuc;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.AnhDanhMuc;
import com.ctrlcctrlv.homeserve.common.LoiApiHelper;
import com.ctrlcctrlv.homeserve.common.TaiAnh;
import com.ctrlcctrlv.homeserve.common.TienTe;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.DanhMucApi;
import com.ctrlcctrlv.homeserve.data.model.DichVu;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Thêm / sửa 1 dịch vụ, ảnh dịch vụ và bảng giá tham chiếu. Form kiểm tra đủ trước khi gửi
// (yêu cầu của môn): tên, đơn vị bắt buộc; giá sàn > 0; giá trần ≥ giá sàn.
// Lưu xong: setResult(RESULT_OK) để danh sách tải lại.
public class DichVuFormActivity extends AppCompatActivity {

    private static final String EXTRA_DANH_MUC_ID = "danh_muc_id";
    private static final String EXTRA_DICH_VU = "dich_vu";
    private static final String EXTRA_TEN_DANH_MUC = "ten_danh_muc";   // để chọn ảnh có sẵn của danh mục
    private static final String TRANG_THAI_ANH = "anh_url";
    private static final long SO_NGUYEN_TOI_DA = 2147483647L;

    public static Intent taoIntentThem(Context context, int danhMucId, String tenDanhMuc) {
        return new Intent(context, DichVuFormActivity.class).putExtra(EXTRA_DANH_MUC_ID, danhMucId)
                .putExtra(EXTRA_TEN_DANH_MUC, tenDanhMuc);
    }

    public static Intent taoIntentSua(Context context, DichVu dv, String tenDanhMuc) {
        return new Intent(context, DichVuFormActivity.class).putExtra(EXTRA_DICH_VU, dv)
                .putExtra(EXTRA_TEN_DANH_MUC, tenDanhMuc);
    }

    // Phải tạo lúc khai báo (xem TaiAnh)
    private final TaiAnh taiAnh = new TaiAnh(this, () -> this);

    private DichVu dangSua;   // null = thêm mới
    private int danhMucId;
    private String tenDanhMuc;
    private String anhUrl;    // ảnh riêng; null = dùng ảnh có sẵn của danh mục
    private TextInputLayout tilTen, tilDonVi, tilGiaSan, tilGiaTran, tilMoTa;
    private ImageView ivAnh;
    private TextView tvAnhGhiChu;
    private View dangTai;
    private Button btnLuu, btnChonAnh, btnBoAnh;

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
        ivAnh = findViewById(R.id.iv_anh);
        tvAnhGhiChu = findViewById(R.id.tv_anh_ghi_chu);
        dangTai = findViewById(R.id.dang_tai);
        btnChonAnh = findViewById(R.id.btn_chon_anh);
        btnBoAnh = findViewById(R.id.btn_bo_anh);
        tenDanhMuc = getIntent().getStringExtra(EXTRA_TEN_DANH_MUC);

        if (dangSua != null && savedInstanceState == null) {
            datChu(tilTen, dangSua.ten);
            datChu(tilDonVi, dangSua.donVi);
            datChu(tilGiaSan, String.valueOf(dangSua.giaSan));
            datChu(tilGiaTran, String.valueOf(dangSua.giaTran));
            datChu(tilMoTa, dangSua.moTa);
        }
        // Xoay màn hình: giữ ảnh vừa chọn (ô chữ tự giữ, ảnh thì phải tự lưu)
        anhUrl = savedInstanceState != null ? savedInstanceState.getString(TRANG_THAI_ANH)
                : dangSua != null ? dangSua.anhUrl : null;
        hienAnh();

        btnChonAnh.setOnClickListener(v -> taiAnh.chon(() -> !isFinishing(),
                () -> { dangTai.setVisibility(View.VISIBLE); btnLuu.setEnabled(false); btnChonAnh.setEnabled(false); },
                url -> {
                    dangTai.setVisibility(View.GONE);
                    btnLuu.setEnabled(true);
                    btnChonAnh.setEnabled(true);
                    anhUrl = url;
                    hienAnh();
                },
                loi -> {
                    dangTai.setVisibility(View.GONE);
                    btnLuu.setEnabled(true);
                    btnChonAnh.setEnabled(true);
                    Toast.makeText(this, loi, Toast.LENGTH_LONG).show();
                }));
        btnBoAnh.setOnClickListener(v -> { anhUrl = null; hienAnh(); });
        btnLuu.setOnClickListener(v -> luu());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(TRANG_THAI_ANH, anhUrl);
    }

    private void hienAnh() {
        AnhDanhMuc.hien(ivAnh, anhUrl, tenDanhMuc);
        boolean coAnhRieng = anhUrl != null;
        tvAnhGhiChu.setText(coAnhRieng ? R.string.dv_anh_rieng : R.string.dv_anh_danh_muc);
        btnChonAnh.setText(coAnhRieng ? R.string.th_doi_anh : R.string.th_chon_anh);
        btnBoAnh.setVisibility(coAnhRieng ? View.VISIBLE : View.GONE);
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
        // Gson bỏ qua null → gửi "" để server hiểu là bỏ ảnh riêng (server đổi "" thành null)
        body.put("anh_url", anhUrl != null ? anhUrl : "");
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

package com.app.homeserve.ui.tho.baogia;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.app.homeserve.R;
import com.app.homeserve.common.LoiApiHelper;
import com.app.homeserve.common.StateView;
import com.app.homeserve.common.TienTe;
import com.app.homeserve.data.api.ApiClient;
import com.app.homeserve.data.api.BaoGiaApi;
import com.app.homeserve.data.api.DanhMucApi;
import com.app.homeserve.data.api.YeuCauApi;
import com.app.homeserve.data.model.BaoGia;
import com.app.homeserve.data.model.ChiTietDon;
import com.app.homeserve.data.model.DichVu;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.textfield.TextInputLayout;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Thợ báo giá 1 đơn ĐANG LÀM (điểm nhấn ① của đề). Mở từ "Việc của tôi".
//  - Đầu màn: dịch vụ + giá tham chiếu (sàn – trần) để thợ biết trước.
//  - Các dòng đã gửi + tổng. Dòng vượt trần (server quyết định) tô đỏ "Vượt giá trần, chờ quản trị xem xét".
//  - Form thêm 1 dòng: hạng mục, số lượng, đơn giá → POST /bao-gia-chi-tiet.
// App KHÔNG chặn đơn giá vượt trần, chỉ cảnh báo dưới ô đơn giá: quyết định là của server.
public class TaoBaoGiaActivity extends AppCompatActivity {

    private static final String EXTRA_YEU_CAU_ID = "yeu_cau_id";
    private static final long SO_NGUYEN_TOI_DA = 2147483647L;

    public static Intent taoIntent(Context context, int yeuCauId) {
        return new Intent(context, TaoBaoGiaActivity.class).putExtra(EXTRA_YEU_CAU_ID, yeuCauId);
    }

    private int yeuCauId;
    private int dichVuId;
    private long giaTran;   // 0 = chưa biết (chưa tải được bảng giá) → không cảnh báo
    private YeuCauApi yeuCauApi;
    private StateView stateView;
    private TextView tvDichVu, tvGiaThamChieu, tvTong;
    private LinearLayout dsDong;
    private TextInputLayout tilHangMuc, tilSoLuong, tilDonGia;
    private Button btnThem;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tao_bao_gia);
        yeuCauId = getIntent().getIntExtra(EXTRA_YEU_CAU_ID, 0);
        yeuCauApi = ApiClient.get(this).create(YeuCauApi.class);

        MaterialToolbar thanhTieuDe = findViewById(R.id.thanh_tieu_de);
        thanhTieuDe.setTitle("Báo giá đơn #" + yeuCauId);
        thanhTieuDe.setNavigationOnClickListener(v -> finish());

        stateView = findViewById(R.id.state_view);
        tvDichVu = findViewById(R.id.tv_dich_vu);
        tvGiaThamChieu = findViewById(R.id.tv_gia_tham_chieu);
        tvTong = findViewById(R.id.tv_tong);
        dsDong = findViewById(R.id.ds_dong);
        tilHangMuc = findViewById(R.id.til_hang_muc);
        tilSoLuong = findViewById(R.id.til_so_luong);
        tilDonGia = findViewById(R.id.til_don_gia);
        btnThem = findViewById(R.id.btn_them);

        stateView.setOnThuLai(this::taiDon);
        btnThem.setOnClickListener(v -> guiDong());
        // Gõ đơn giá cao hơn giá trần → nhắc trước (vẫn gửi được)
        tilDonGia.getEditText().addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                Long donGia = TienTe.doc(s.toString());
                tilDonGia.setHelperText(giaTran > 0 && donGia != null && donGia > giaTran
                        ? "Cao hơn giá trần " + TienTe.hien(giaTran) + ", quản trị sẽ xem xét" : null);
            }
        });

        taiDon();
    }

    // 1. Chi tiết đơn (lấy dich_vu_id + các dòng đã gửi) → 2. bảng giá của dịch vụ đó
    private void taiDon() {
        stateView.showLoading();
        yeuCauApi.layChiTiet(yeuCauId).enqueue(new Callback<ChiTietDon>() {
            @Override
            public void onResponse(@NonNull Call<ChiTietDon> call, @NonNull Response<ChiTietDon> res) {
                if (isFinishing()) return;
                if (!res.isSuccessful() || res.body() == null) {
                    stateView.showError(LoiApiHelper.thongBao(res));
                    return;
                }
                ChiTietDon don = res.body();
                dichVuId = don.dichVuId;
                tvDichVu.setText(don.tenDichVu);
                hienCacDong(don);
                stateView.showContent();
                taiBangGia();
            }

            @Override
            public void onFailure(@NonNull Call<ChiTietDon> call, @NonNull Throwable t) {
                if (!isFinishing()) stateView.showError(LoiApiHelper.LOI_MANG);
            }
        });
    }

    // Không tải được bảng giá thì chỉ thiếu dòng tham chiếu, vẫn báo giá được → không chặn màn
    private void taiBangGia() {
        ApiClient.get(this).create(DanhMucApi.class).layBangGia(dichVuId).enqueue(new Callback<DichVu>() {
            @Override
            public void onResponse(@NonNull Call<DichVu> call, @NonNull Response<DichVu> res) {
                if (isFinishing() || !res.isSuccessful() || res.body() == null) return;
                DichVu dv = res.body();
                giaTran = dv.giaTran;
                tvGiaThamChieu.setText("Giá tham chiếu: " + TienTe.khoang(dv.giaSan, dv.giaTran) + " / " + dv.donVi);
            }

            @Override
            public void onFailure(@NonNull Call<DichVu> call, @NonNull Throwable t) { }
        });
    }

    private void hienCacDong(ChiTietDon don) {
        dsDong.removeAllViews();
        long tong = 0;
        int mauDo = MaterialColors.getColor(dsDong, androidx.appcompat.R.attr.colorError);
        if (don.baoGia == null || don.baoGia.isEmpty()) {
            themChu("Chưa gửi dòng nào");
        } else {
            for (BaoGia bg : don.baoGia) {
                tong += bg.thanhTien;
                TextView tv = themChu(bg.hangMuc + ": " + bg.soLuong + " × " + TienTe.hien(bg.donGia)
                        + " = " + TienTe.hien(bg.thanhTien)
                        + (bg.vuotTran ? "\nVượt giá trần, chờ quản trị xem xét" : ""));
                if (bg.vuotTran) tv.setTextColor(mauDo);
            }
        }
        tvTong.setText("Tổng: " + TienTe.hien(tong));
    }

    private TextView themChu(String chu) {
        TextView tv = new TextView(this);
        tv.setText(chu);
        tv.setPadding(0, 12, 0, 0);
        dsDong.addView(tv);
        return tv;
    }

    private void guiDong() {
        tilHangMuc.setError(null);
        tilSoLuong.setError(null);
        tilDonGia.setError(null);

        String hangMuc = chu(tilHangMuc);
        Long soLuong = TienTe.doc(chu(tilSoLuong));
        Long donGia = TienTe.doc(chu(tilDonGia));
        boolean dung = true;
        if (hangMuc.isEmpty()) { tilHangMuc.setError("Nhập hạng mục"); dung = false; }
        if (soLuong == null || soLuong <= 0 || soLuong > 100000) { tilSoLuong.setError("Số lượng > 0"); dung = false; }
        if (donGia == null || donGia <= 0 || donGia > SO_NGUYEN_TOI_DA) { tilDonGia.setError("Đơn giá > 0"); dung = false; }
        if (dung && soLuong * donGia > SO_NGUYEN_TOI_DA) { tilDonGia.setError("Thành tiền quá lớn"); dung = false; }
        if (!dung) return;

        Map<String, Object> body = new HashMap<>();
        body.put("yeu_cau_id", yeuCauId);
        body.put("dich_vu_id", dichVuId);
        body.put("hang_muc", hangMuc);
        body.put("so_luong", soLuong);
        body.put("don_gia", donGia);

        btnThem.setEnabled(false);   // chống bấm 2 lần → gửi trùng 2 dòng
        ApiClient.get(this).create(BaoGiaApi.class).themDong(body).enqueue(new Callback<BaoGia>() {
            @Override
            public void onResponse(@NonNull Call<BaoGia> call, @NonNull Response<BaoGia> res) {
                if (isFinishing()) return;
                btnThem.setEnabled(true);
                if (res.isSuccessful() && res.body() != null) {
                    Toast.makeText(TaoBaoGiaActivity.this, res.body().vuotTran
                            ? "Đã gửi. Dòng này vượt giá trần, quản trị sẽ xem xét"
                            : "Đã gửi dòng báo giá", Toast.LENGTH_LONG).show();
                    tilHangMuc.getEditText().setText("");
                    tilDonGia.getEditText().setText("");
                    tilSoLuong.getEditText().setText("1");
                    taiDon();
                } else {
                    LoiApiHelper.Loi loi = LoiApiHelper.doc(res);
                    if ("hang_muc".equals(loi.truong)) tilHangMuc.setError(loi.thongBao);
                    else if ("so_luong".equals(loi.truong)) tilSoLuong.setError(loi.thongBao);
                    else if ("don_gia".equals(loi.truong)) tilDonGia.setError(loi.thongBao);
                    else Toast.makeText(TaoBaoGiaActivity.this, loi.thongBao, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<BaoGia> call, @NonNull Throwable t) {
                if (isFinishing()) return;
                btnThem.setEnabled(true);
                Toast.makeText(TaoBaoGiaActivity.this, LoiApiHelper.LOI_MANG, Toast.LENGTH_LONG).show();
            }
        });
    }

    private static String chu(TextInputLayout til) {
        return til.getEditText() == null || til.getEditText().getText() == null
                ? "" : til.getEditText().getText().toString().trim();
    }
}

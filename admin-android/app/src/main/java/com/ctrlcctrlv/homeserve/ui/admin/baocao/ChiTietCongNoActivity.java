package com.ctrlcctrlv.homeserve.ui.admin.baocao;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.LoiApiHelper;
import com.ctrlcctrlv.homeserve.common.NgayVN;
import com.ctrlcctrlv.homeserve.common.StateView;
import com.ctrlcctrlv.homeserve.common.TienTe;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.BaoCaoApi;
import com.ctrlcctrlv.homeserve.data.model.CongNo;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Chi tiết công nợ 1 thợ (GET /tho/:id/cong-no) + ghi nhận thợ nộp tiền (POST /tho/:id/nop-hoa-hong).
// Ghi nộp thành công thì setResult(RESULT_OK) để danh sách công nợ biết mà tải lại.
public class ChiTietCongNoActivity extends AppCompatActivity {

    private static final String EXTRA_THO_ID = "tho_id";
    private static final String EXTRA_TEN = "ten_tho";

    private BaoCaoApi api;
    private int thoId;
    private StateView stateView;
    private TextView tvConNo, tvPhatSinh, tvDaNop, tvTieuDeThanhToan, tvTieuDeLichSuNop;
    private LinearLayout dsThanhToan, dsLichSuNop;
    private Button btnGhiNop;
    // Số còn nợ của lần tải gần nhất: dùng để điền sẵn ô số tiền và chặn nộp quá
    private long conNo;

    // Cách mở màn này (để nơi gọi khỏi phải nhớ tên các EXTRA)
    public static Intent taoIntent(Context context, int thoId, String ten) {
        Intent i = new Intent(context, ChiTietCongNoActivity.class);
        i.putExtra(EXTRA_THO_ID, thoId);
        i.putExtra(EXTRA_TEN, ten);
        return i;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chi_tiet_cong_no);

        thoId = getIntent().getIntExtra(EXTRA_THO_ID, -1);
        api = ApiClient.get(this).create(BaoCaoApi.class);

        MaterialToolbar thanhTieuDe = findViewById(R.id.thanh_tieu_de);
        thanhTieuDe.setTitle(getIntent().getStringExtra(EXTRA_TEN));
        thanhTieuDe.setNavigationOnClickListener(v -> finish());

        stateView = findViewById(R.id.state_view);
        tvConNo = findViewById(R.id.tv_con_no);
        tvPhatSinh = findViewById(R.id.tv_phat_sinh);
        tvDaNop = findViewById(R.id.tv_da_nop);
        tvTieuDeThanhToan = findViewById(R.id.tv_tieu_de_thanh_toan);
        tvTieuDeLichSuNop = findViewById(R.id.tv_tieu_de_lich_su_nop);
        dsThanhToan = findViewById(R.id.ds_thanh_toan);
        dsLichSuNop = findViewById(R.id.ds_lich_su_nop);
        btnGhiNop = findViewById(R.id.btn_ghi_nop);

        stateView.setOnThuLai(this::taiChiTiet);
        btnGhiNop.setOnClickListener(v -> hienHopGhiNop());

        taiChiTiet();
    }

    private void taiChiTiet() {
        stateView.showLoading();
        api.chiTietCongNo(thoId).enqueue(new Callback<CongNo.ChiTiet>() {
            @Override
            public void onResponse(@NonNull Call<CongNo.ChiTiet> call, @NonNull Response<CongNo.ChiTiet> response) {
                if (isFinishing() || isDestroyed()) return;
                if (response.isSuccessful() && response.body() != null) {
                    hienChiTiet(response.body());
                    stateView.showContent();
                } else {
                    stateView.showError(LoiApiHelper.thongBao(response));
                }
            }

            @Override
            public void onFailure(@NonNull Call<CongNo.ChiTiet> call, @NonNull Throwable t) {
                if (isFinishing() || isDestroyed()) return;
                stateView.showError(LoiApiHelper.LOI_MANG);
            }
        });
    }

    private void hienChiTiet(CongNo.ChiTiet ct) {
        conNo = ct.conNo;
        tvConNo.setText(TienTe.hien(ct.conNo));
        tvPhatSinh.setText(getString(R.string.cn_phat_sinh) + ": " + TienTe.hien(ct.hoaHongPhatSinh)
                + " (" + ct.soDonDaThanhToan + " đơn, doanh thu " + TienTe.hien(ct.tongDoanhThu) + ")");
        tvDaNop.setText(getString(R.string.cn_da_nop) + ": " + TienTe.hien(ct.daNop));
        // Hết nợ thì không cho ghi nộp nữa (server cũng chặn, đây chỉ để khỏi bấm vô ích)
        btnGhiNop.setEnabled(ct.conNo > 0);

        List<CongNo.ThanhToan> thanhToan = ct.thanhToan;
        int soThanhToan = thanhToan != null ? thanhToan.size() : 0;
        tvTieuDeThanhToan.setText("Thanh toán (" + soThanhToan + ")");
        dsThanhToan.removeAllViews();
        if (soThanhToan == 0) {
            themDong(dsThanhToan, "Chưa có đơn nào được thanh toán", null, null, null);
        } else {
            for (CongNo.ThanhToan t : thanhToan) {
                String hinhThuc = "CHUYEN_KHOAN".equals(t.hinhThuc) ? "Chuyển khoản" : "Tiền mặt";
                themDong(dsThanhToan,
                        "#" + t.yeuCauId + " · " + t.tenDichVu,
                        NgayVN.hien(t.thoiDiem) + " · " + hinhThuc,
                        "+" + TienTe.hien(t.hoaHongSan),
                        "trên " + TienTe.hien(t.tongTien));
            }
        }

        List<CongNo.LanNop> lichSu = ct.lichSuNop;
        int soLanNop = lichSu != null ? lichSu.size() : 0;
        tvTieuDeLichSuNop.setText("Lịch sử nộp (" + soLanNop + ")");
        dsLichSuNop.removeAllViews();
        if (soLanNop == 0) {
            themDong(dsLichSuNop, "Thợ chưa nộp lần nào", null, null, null);
        } else {
            for (CongNo.LanNop n : lichSu) {
                String duoi = TextUtils.isEmpty(n.ghiChu) ? "" : n.ghiChu;
                if (n.nguoiGhi != null) duoi += (duoi.isEmpty() ? "" : " · ") + "ghi bởi " + n.nguoiGhi;
                themDong(dsLichSuNop, NgayVN.hien(n.ngayNop), duoi, TienTe.hien(n.soTien), null);
            }
        }
    }

    // Thêm 1 dòng item_dong_cong_no vào danh sách. Chữ nào null thì ẩn ô đó.
    private void themDong(LinearLayout ds, String tren, String duoi, String soTien, String soTienPhu) {
        View dong = LayoutInflater.from(this).inflate(R.layout.item_dong_cong_no, ds, false);
        datChu(dong.findViewById(R.id.tv_tren), tren);
        datChu(dong.findViewById(R.id.tv_duoi), duoi);
        datChu(dong.findViewById(R.id.tv_so_tien), soTien);
        datChu(dong.findViewById(R.id.tv_so_tien_phu), soTienPhu);
        ds.addView(dong);
    }

    private static void datChu(TextView tv, String chu) {
        tv.setText(chu);
        tv.setVisibility(TextUtils.isEmpty(chu) ? View.GONE : View.VISIBLE);
    }

    // Hộp ghi nộp: điền sẵn số còn nợ (thường thợ nộp hết). Nút "Ghi nộp" tự xử lý,
    // KHÔNG để hộp tự đóng, để lúc số tiền sai thì báo lỗi ngay ô đó mà hộp vẫn mở.
    private void hienHopGhiNop() {
        View noiDung = LayoutInflater.from(this).inflate(R.layout.dialog_nop_hoa_hong, null);
        TextInputLayout tilSoTien = noiDung.findViewById(R.id.til_so_tien);
        TextInputEditText edtSoTien = noiDung.findViewById(R.id.edt_so_tien);
        TextInputEditText edtGhiChu = noiDung.findViewById(R.id.edt_ghi_chu);
        edtSoTien.setText(String.valueOf(conNo));
        tilSoTien.setHelperText("Còn nợ " + TienTe.hien(conNo));

        AlertDialog hop = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cn_ghi_nop)
                .setView(noiDung)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Ghi nộp", null)   // gắn xử lý ở dưới để hộp không tự đóng
                .create();
        hop.setOnShowListener(d -> {
            Button nutGhi = hop.getButton(AlertDialog.BUTTON_POSITIVE);
            nutGhi.setOnClickListener(v -> {
                tilSoTien.setError(null);
                Long soTien = TienTe.doc(String.valueOf(edtSoTien.getText()));
                if (soTien == null || soTien <= 0) {
                    tilSoTien.setError("Nhập số tiền lớn hơn 0");
                    return;
                }
                if (soTien > conNo) {
                    tilSoTien.setError("Lớn hơn số còn nợ (" + TienTe.hien(conNo) + ")");
                    return;
                }
                String ghiChu = String.valueOf(edtGhiChu.getText()).trim();
                guiGhiNop(hop, nutGhi, tilSoTien, soTien, ghiChu);
            });
        });
        hop.show();
    }

    private void guiGhiNop(AlertDialog hop, Button nutGhi, TextInputLayout tilSoTien, long soTien, String ghiChu) {
        Map<String, Object> body = new HashMap<>();
        body.put("so_tien", soTien);
        if (!ghiChu.isEmpty()) body.put("ghi_chu", ghiChu);

        nutGhi.setEnabled(false);   // chặn bấm 2 lần → ghi nộp 2 lần
        api.nopHoaHong(thoId, body).enqueue(new Callback<CongNo.KetQuaNop>() {
            @Override
            public void onResponse(@NonNull Call<CongNo.KetQuaNop> call, @NonNull Response<CongNo.KetQuaNop> response) {
                if (isFinishing() || isDestroyed()) return;
                if (response.isSuccessful()) {
                    hop.dismiss();
                    setResult(RESULT_OK);   // danh sách công nợ sẽ tải lại khi quay về
                    Toast.makeText(ChiTietCongNoActivity.this,
                            "Đã ghi nộp " + TienTe.hien(soTien), Toast.LENGTH_SHORT).show();
                    taiChiTiet();
                } else {
                    nutGhi.setEnabled(true);
                    // 409: số còn nợ vừa đổi (người khác vừa ghi) → server báo số còn lại, hiện ngay ô số tiền
                    LoiApiHelper.Loi loi = LoiApiHelper.doc(response);
                    if ("so_tien".equals(loi.truong)) tilSoTien.setError(loi.thongBao);
                    else Toast.makeText(ChiTietCongNoActivity.this, loi.thongBao, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<CongNo.KetQuaNop> call, @NonNull Throwable t) {
                if (isFinishing() || isDestroyed()) return;
                nutGhi.setEnabled(true);
                Toast.makeText(ChiTietCongNoActivity.this, LoiApiHelper.LOI_MANG, Toast.LENGTH_SHORT).show();
            }
        });
    }
}

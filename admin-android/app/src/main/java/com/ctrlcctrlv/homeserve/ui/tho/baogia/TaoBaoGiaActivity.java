package com.ctrlcctrlv.homeserve.ui.tho.baogia;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.GoiApi;
import com.ctrlcctrlv.homeserve.common.HangSo;
import com.ctrlcctrlv.homeserve.common.LoiApiHelper;
import com.ctrlcctrlv.homeserve.common.StateView;
import com.ctrlcctrlv.homeserve.common.TienTe;
import com.ctrlcctrlv.homeserve.common.XacNhanDialog;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.BaoGiaApi;
import com.ctrlcctrlv.homeserve.data.api.DanhMucApi;
import com.ctrlcctrlv.homeserve.data.api.YeuCauApi;
import com.ctrlcctrlv.homeserve.data.model.BaoGia;
import com.ctrlcctrlv.homeserve.data.model.ChiTietDon;
import com.ctrlcctrlv.homeserve.data.model.DichVu;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Thợ báo giá 1 đơn (điểm nhấn ① của đề). Mở từ "Việc của tôi".
//  - Đầu màn: dịch vụ + giá tham chiếu (sàn – trần) để thợ biết trước.
//  - Phiếu báo giá: các dòng chia nhóm Vật tư / Công thợ / Phí khác, mỗi nhóm có tổng, cuối phiếu là tổng cộng.
//    Dòng vượt trần (server quyết định) tô đỏ. Dòng quản trị đã xem xét có ổ khóa, không sửa được.
//  - "Thêm dòng" / bấm 1 dòng → bottom sheet: loại, hạng mục, số lượng + đơn vị, đơn giá, ghi chú.
//    Sửa / xóa chỉ khi đơn ĐANG LÀM (server cũng chặn, trả 409).
// App KHÔNG chặn đơn giá vượt trần, chỉ nhắc dưới ô đơn giá: quyết định là của server.
public class TaoBaoGiaActivity extends AppCompatActivity {

    private static final String EXTRA_YEU_CAU_ID = "yeu_cau_id";
    private static final long SO_NGUYEN_TOI_DA = 2147483647L;

    public static Intent taoIntent(Context context, int yeuCauId) {
        return new Intent(context, TaoBaoGiaActivity.class).putExtra(EXTRA_YEU_CAU_ID, yeuCauId);
    }

    private int yeuCauId;
    private int dichVuId;
    private long giaTran;              // 0 = chưa biết (chưa tải được bảng giá) → không nhắc
    private String donViDichVu;        // đơn vị của dịch vụ, gợi ý sẵn cho dòng "Công thợ"
    private boolean suaDuoc;           // đơn đang làm → được thêm / sửa / xóa dòng
    private YeuCauApi yeuCauApi;
    private BaoGiaApi baoGiaApi;
    private StateView stateView;
    private TextView tvDichVu, tvGiaThamChieu, tvTong, tvChuaCoDong;
    private LinearLayout dsDong;
    private Button btnThem;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tao_bao_gia);
        yeuCauId = getIntent().getIntExtra(EXTRA_YEU_CAU_ID, 0);
        yeuCauApi = ApiClient.get(this).create(YeuCauApi.class);
        baoGiaApi = ApiClient.get(this).create(BaoGiaApi.class);

        MaterialToolbar thanhTieuDe = findViewById(R.id.thanh_tieu_de);
        thanhTieuDe.setTitle("Báo giá đơn #" + yeuCauId);
        thanhTieuDe.setNavigationOnClickListener(v -> finish());

        stateView = findViewById(R.id.state_view);
        tvDichVu = findViewById(R.id.tv_dich_vu);
        tvGiaThamChieu = findViewById(R.id.tv_gia_tham_chieu);
        tvTong = findViewById(R.id.tv_tong);
        tvChuaCoDong = findViewById(R.id.tv_chua_co_dong);
        dsDong = findViewById(R.id.ds_dong);
        btnThem = findViewById(R.id.btn_them);

        stateView.setOnThuLai(() -> taiDon(false));
        btnThem.setOnClickListener(v -> moDong(null));
        taiDon(false);
    }

    // 1. Chi tiết đơn (dich_vu_id, trạng thái, các dòng đã gửi) → 2. bảng giá của dịch vụ đó.
    // imLang = true: tải lại sau khi lưu / xóa, không che màn bằng vòng xoay.
    private void taiDon(boolean imLang) {
        if (!imLang) stateView.showLoading();
        yeuCauApi.layChiTiet(yeuCauId).enqueue(new Callback<ChiTietDon>() {
            @Override
            public void onResponse(@NonNull Call<ChiTietDon> call, @NonNull Response<ChiTietDon> res) {
                if (isFinishing()) return;
                if (!res.isSuccessful() || res.body() == null) {
                    if (imLang) Toast.makeText(TaoBaoGiaActivity.this, LoiApiHelper.thongBao(res), Toast.LENGTH_LONG).show();
                    else stateView.showError(LoiApiHelper.thongBao(res));
                    return;
                }
                ChiTietDon don = res.body();
                boolean lanDau = dichVuId == 0;
                dichVuId = don.dichVuId;
                suaDuoc = HangSo.TrangThaiYeuCau.DANG_LAM.equals(don.trangThai);
                tvDichVu.setText(don.tenDichVu);
                btnThem.setVisibility(suaDuoc ? View.VISIBLE : View.GONE);
                hienPhieu(don.baoGia != null ? don.baoGia : Collections.emptyList());
                stateView.showContent();
                if (lanDau) taiBangGia();
            }

            @Override
            public void onFailure(@NonNull Call<ChiTietDon> call, @NonNull Throwable t) {
                if (isFinishing()) return;
                if (imLang) Toast.makeText(TaoBaoGiaActivity.this, LoiApiHelper.LOI_MANG, Toast.LENGTH_LONG).show();
                else stateView.showError(LoiApiHelper.LOI_MANG);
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
                donViDichVu = dv.donVi;
                tvGiaThamChieu.setText("Giá tham chiếu " + TienTe.khoang(dv.giaSan, dv.giaTran) + " / " + dv.donVi);
            }

            @Override
            public void onFailure(@NonNull Call<DichVu> call, @NonNull Throwable t) { }
        });
    }

    // ---------- Phiếu báo giá ----------

    private void hienPhieu(List<BaoGia> cacDong) {
        dsDong.removeAllViews();
        tvChuaCoDong.setVisibility(cacDong.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inf = getLayoutInflater();
        long tong = 0;
        for (String loai : HangSo.LOAI_DONG) {
            List<BaoGia> nhom = trongNhom(cacDong, loai);
            if (nhom.isEmpty()) continue;
            long tongNhom = 0;
            for (BaoGia bg : nhom) tongNhom += bg.thanhTien;
            tong += tongNhom;

            View dau = inf.inflate(R.layout.item_nhom_bao_gia, dsDong, false);
            ((TextView) dau.findViewById(R.id.tv_ten_nhom)).setText(HangSo.tenHienThi(loai));
            ((TextView) dau.findViewById(R.id.tv_tong_nhom)).setText(TienTe.hien(tongNhom));
            dsDong.addView(dau);
            for (BaoGia bg : nhom) dsDong.addView(taoDong(inf, bg));
        }
        tvTong.setText(TienTe.hien(tong));
    }

    private View taoDong(LayoutInflater inf, BaoGia bg) {
        View v = inf.inflate(R.layout.item_dong_bao_gia, dsDong, false);
        TextView tvHangMuc = v.findViewById(R.id.tv_hang_muc);
        TextView tvGhiChu = v.findViewById(R.id.tv_ghi_chu);
        TextView tvTrangThai = v.findViewById(R.id.tv_trang_thai);
        TextView tvThanhTien = v.findViewById(R.id.tv_thanh_tien);

        tvHangMuc.setText(bg.hangMuc);
        ((TextView) v.findViewById(R.id.tv_chi_tiet)).setText(dongSoLuong(bg));
        tvThanhTien.setText(TienTe.hien(bg.thanhTien));
        if (bg.ghiChu != null && !bg.ghiChu.isEmpty()) {
            tvGhiChu.setText(bg.ghiChu);
            tvGhiChu.setVisibility(View.VISIBLE);
        }

        if (bg.daXemXet) {
            // Quản trị đã xem xét → khóa dòng, icon ổ khóa ngay sau tên
            tvHangMuc.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_khoa, 0);
            tvTrangThai.setText("Quản trị đã xem xét");
            tvTrangThai.setTextColor(MaterialColors.getColor(v, com.google.android.material.R.attr.colorOnSurfaceVariant));
            tvTrangThai.setVisibility(View.VISIBLE);
        } else if (bg.vuotTran) {
            int mauDo = MaterialColors.getColor(v, androidx.appcompat.R.attr.colorError);
            tvTrangThai.setText("Vượt giá trần · chờ quản trị xem xét");
            tvTrangThai.setTextColor(mauDo);
            tvTrangThai.setVisibility(View.VISIBLE);
            tvThanhTien.setTextColor(mauDo);
        }

        if (suaDuoc && !bg.daXemXet) {
            v.setOnClickListener(x -> moDong(bg));
        } else {
            v.setBackground(null);   // không bấm được thì cũng không có hiệu ứng nhấn
        }
        return v;
    }

    // Dòng có loai null (dữ liệu trước nâng cấp) tính là Công thợ, giống mặc định của server
    static List<BaoGia> trongNhom(List<BaoGia> cacDong, String loai) {
        List<BaoGia> ra = new ArrayList<>();
        for (BaoGia bg : cacDong) {
            String cua = bg.loai != null ? bg.loai : "CONG_THO";
            if (cua.equals(loai)) ra.add(bg);
        }
        return ra;
    }

    // "2 cái × 150.000 đ" (không có đơn vị thì "2 × 150.000 đ"). Màn quản trị "Vượt trần" dùng chung.
    public static String dongSoLuong(BaoGia bg) {
        String donVi = bg.donVi != null && !bg.donVi.isEmpty() ? " " + bg.donVi : "";
        return bg.soLuong + donVi + " × " + TienTe.hien(bg.donGia);
    }

    // ---------- Sheet thêm / sửa 1 dòng ----------

    // cu = null: thêm dòng mới
    private void moDong(@Nullable BaoGia cu) {
        BottomSheetDialog hop = new BottomSheetDialog(this);
        View v = getLayoutInflater().inflate(R.layout.sheet_dong_bao_gia, null, false);
        hop.setContentView(v);
        hop.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        hop.getBehavior().setSkipCollapsed(true);

        ((TextView) v.findViewById(R.id.tv_tieu_de)).setText(cu == null ? R.string.bg_them_dong : R.string.bg_sua_dong);
        TextInputLayout tilHangMuc = v.findViewById(R.id.til_hang_muc);
        TextInputLayout tilSoLuong = v.findViewById(R.id.til_so_luong);
        TextInputLayout tilDonVi = v.findViewById(R.id.til_don_vi);
        TextInputLayout tilDonGia = v.findViewById(R.id.til_don_gia);
        TextInputLayout tilGhiChu = v.findViewById(R.id.til_ghi_chu);
        TextView tvThanhTien = v.findViewById(R.id.tv_thanh_tien);
        Button btnLuu = v.findViewById(R.id.btn_luu);
        Button btnXoa = v.findViewById(R.id.btn_xoa);

        String loaiDau = cu != null && cu.loai != null ? cu.loai : "CONG_THO";
        ChipGroup nhomLoai = v.findViewById(R.id.nhom_loai);
        for (String loai : HangSo.LOAI_DONG) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_chon, nhomLoai, false);
            chip.setId(View.generateViewId());
            chip.setText(HangSo.tenHienThi(loai));
            chip.setTag(loai);
            nhomLoai.addView(chip);
            if (loai.equals(loaiDau)) chip.setChecked(true);
        }

        if (cu != null) {
            datChu(tilHangMuc, cu.hangMuc);
            datChu(tilSoLuong, String.valueOf(cu.soLuong));
            datChu(tilDonVi, cu.donVi);
            datChu(tilDonGia, String.valueOf(cu.donGia));
            datChu(tilGhiChu, cu.ghiChu);
        } else {
            datChu(tilSoLuong, "1");
            datChu(tilDonVi, donViDichVu);   // dòng mới mặc định là Công thợ → đơn vị của dịch vụ
        }
        btnXoa.setVisibility(cu != null ? View.VISIBLE : View.GONE);

        // Đổi loại: đơn vị đang là đơn vị gợi ý của dịch vụ thì bỏ (vật tư thường tính "cái", "m"...),
        // quay lại Công thợ mà ô đang trống thì gợi ý lại.
        nhomLoai.setOnCheckedStateChangeListener((g, ids) -> {
            if (ids.isEmpty() || donViDichVu == null) return;
            boolean congTho = "CONG_THO".equals(nhomLoai.findViewById(ids.get(0)).getTag());
            String dv = chu(tilDonVi);
            if (!congTho && dv.equals(donViDichVu)) datChu(tilDonVi, "");
            else if (congTho && dv.isEmpty()) datChu(tilDonVi, donViDichVu);
        });

        // Gõ số lượng / đơn giá → tính thành tiền; đơn giá cao hơn giá trần → nhắc trước (vẫn lưu được)
        Runnable tinhLai = () -> {
            Long sl = TienTe.doc(chu(tilSoLuong));
            Long dg = TienTe.doc(chu(tilDonGia));
            tvThanhTien.setText(sl != null && dg != null && sl * dg <= SO_NGUYEN_TOI_DA ? TienTe.hien(sl * dg) : "—");
            tilDonGia.setHelperText(giaTran > 0 && dg != null && dg > giaTran
                    ? "Cao hơn giá trần " + TienTe.hien(giaTran) + ", quản trị sẽ xem xét" : null);
        };
        TextWatcher theoDoi = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { tinhLai.run(); }
        };
        tilSoLuong.getEditText().addTextChangedListener(theoDoi);
        tilDonGia.getEditText().addTextChangedListener(theoDoi);
        tinhLai.run();

        btnXoa.setOnClickListener(b -> XacNhanDialog.hoiXoa(this, "dòng \"" + cu.hangMuc + "\"", () -> {
            hop.dismiss();
            GoiApi.guiLenh(this, () -> !isFinishing(), baoGiaApi.xoaDong(cu.id), "Đã xóa dòng", () -> taiDon(true));
        }));

        btnLuu.setOnClickListener(b -> {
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
            body.put("loai", nhomLoai.findViewById(nhomLoai.getCheckedChipId()).getTag());
            body.put("hang_muc", hangMuc);
            body.put("so_luong", soLuong);
            body.put("don_gia", donGia);
            // Ô trống thì không gửi → server lưu null (sửa dòng cũng vậy: server nhận lại đủ nội dung dòng)
            if (!chu(tilDonVi).isEmpty()) body.put("don_vi", chu(tilDonVi));
            if (!chu(tilGhiChu).isEmpty()) body.put("ghi_chu", chu(tilGhiChu));
            Call<BaoGia> goi;
            if (cu == null) {
                body.put("yeu_cau_id", yeuCauId);
                body.put("dich_vu_id", dichVuId);
                goi = baoGiaApi.themDong(body);
            } else {
                goi = baoGiaApi.suaDong(cu.id, body);
            }

            btnLuu.setEnabled(false);   // chống bấm 2 lần → gửi trùng 2 dòng
            goi.enqueue(new Callback<BaoGia>() {
                @Override
                public void onResponse(@NonNull Call<BaoGia> call, @NonNull Response<BaoGia> res) {
                    if (isFinishing()) return;
                    btnLuu.setEnabled(true);
                    if (res.isSuccessful() && res.body() != null) {
                        hop.dismiss();
                        Toast.makeText(TaoBaoGiaActivity.this, res.body().vuotTran
                                ? "Đã lưu. Dòng này vượt giá trần, quản trị sẽ xem xét"
                                : "Đã lưu", Toast.LENGTH_LONG).show();
                        taiDon(true);
                        return;
                    }
                    LoiApiHelper.Loi loi = LoiApiHelper.doc(res);
                    if ("hang_muc".equals(loi.truong)) tilHangMuc.setError(loi.thongBao);
                    else if ("so_luong".equals(loi.truong)) tilSoLuong.setError(loi.thongBao);
                    else if ("don_gia".equals(loi.truong)) tilDonGia.setError(loi.thongBao);
                    else if ("don_vi".equals(loi.truong)) tilDonVi.setError(loi.thongBao);
                    else if ("ghi_chu".equals(loi.truong)) tilGhiChu.setError(loi.thongBao);
                    else {
                        Toast.makeText(TaoBaoGiaActivity.this, loi.thongBao, Toast.LENGTH_LONG).show();
                        if (res.code() == 409) {   // đơn vừa xong / quản trị vừa xem xét → đóng sheet, tải lại
                            hop.dismiss();
                            taiDon(true);
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull Call<BaoGia> call, @NonNull Throwable t) {
                    if (isFinishing()) return;
                    btnLuu.setEnabled(true);
                    Toast.makeText(TaoBaoGiaActivity.this, LoiApiHelper.LOI_MANG, Toast.LENGTH_LONG).show();
                }
            });
        });
        hop.show();
    }

    private static void datChu(TextInputLayout til, @Nullable String chu) {
        if (til.getEditText() != null) til.getEditText().setText(chu != null ? chu : "");
    }

    private static String chu(TextInputLayout til) {
        return til.getEditText() == null || til.getEditText().getText() == null
                ? "" : til.getEditText().getText().toString().trim();
    }
}

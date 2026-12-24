package com.ctrlcctrlv.homeserve.ui.tho.hoso;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.ChonNgheKhuVuc;
import com.ctrlcctrlv.homeserve.common.HangSo;
import com.ctrlcctrlv.homeserve.common.LoiApiHelper;
import com.ctrlcctrlv.homeserve.common.Phieu;
import com.ctrlcctrlv.homeserve.common.StateView;
import com.ctrlcctrlv.homeserve.common.TaiAnh;
import com.ctrlcctrlv.homeserve.common.TheBangCap;
import com.ctrlcctrlv.homeserve.common.XacNhanDialog;
import com.ctrlcctrlv.homeserve.common.XemAnh;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.AuthApi;
import com.ctrlcctrlv.homeserve.data.api.HoSoThoApi;
import com.ctrlcctrlv.homeserve.data.model.BangCap;
import com.ctrlcctrlv.homeserve.data.model.DanhMuc;
import com.ctrlcctrlv.homeserve.data.model.HoSoTho;
import com.ctrlcctrlv.homeserve.data.model.NguoiDung;
import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Tab Hồ sơ của thợ.
//  - Tài khoản: họ tên, email, SĐT (GET /auth/toi) + trạng thái duyệt (GET /tho/ho-so).
//  - Hồ sơ nhận việc: nhiều nghề (thợ đa năng), khu vực, kinh nghiệm, giới thiệu,
//    bằng cấp (thêm / sửa / xóa trong bottom sheet), ảnh giấy tờ tùy thân.
//  - Mọi thay đổi chỉ nằm trên máy cho tới khi bấm "Gửi hồ sơ" → POST /tho/ho-so → hồ sơ về Chờ duyệt.
public class HoSoFragment extends Fragment {

    private static final int KINH_NGHIEM_TOI_DA = 60;   // giống server khi đăng ký thợ
    private static final int BANG_CAP_TOI_DA = 10;      // giống server (hoSoTho.ts)

    // Phải tạo lúc khai báo (xem TaiAnh)
    private final TaiAnh taiAnh = new TaiAnh(this, this::requireContext);

    private HoSoThoApi api;
    private StateView stateView;
    private TextView tvHoTen, tvLienHe, tvTrangThai, tvLyDo, tvBangCapRong;
    private TextInputLayout tilKinhNghiem, tilGioiThieu;
    private LinearLayout dsBangCap;
    private ImageView ivGiayTo;
    private View dangTaiGiayTo;
    private Button btnGui, btnChonGiayTo, btnThemBangCap;
    private ChonNgheKhuVuc chon;

    private final List<BangCap> bangCap = new ArrayList<>();
    private String giayToUrl;

    public HoSoFragment() {
        super(R.layout.fragment_tho_hoso);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        api = ApiClient.get(requireContext()).create(HoSoThoApi.class);
        stateView = view.findViewById(R.id.state_view);
        tvHoTen = view.findViewById(R.id.tv_ho_ten);
        tvLienHe = view.findViewById(R.id.tv_lien_he);
        tvTrangThai = view.findViewById(R.id.tv_trang_thai);
        tvLyDo = view.findViewById(R.id.tv_ly_do);
        tilKinhNghiem = view.findViewById(R.id.til_kinh_nghiem);
        tilGioiThieu = view.findViewById(R.id.til_gioi_thieu);
        dsBangCap = view.findViewById(R.id.ds_bang_cap);
        tvBangCapRong = view.findViewById(R.id.tv_bang_cap_rong);
        btnThemBangCap = view.findViewById(R.id.btn_them_bang_cap);
        ivGiayTo = view.findViewById(R.id.iv_giay_to);
        dangTaiGiayTo = view.findViewById(R.id.dang_tai_giay_to);
        btnChonGiayTo = view.findViewById(R.id.btn_chon_giay_to);
        btnGui = view.findViewById(R.id.btn_gui);

        stateView.setOnThuLai(this::taiTaiKhoan);
        chon = new ChonNgheKhuVuc(requireContext(), view.findViewById(R.id.nhom_nghe), view.findViewById(R.id.sp_khu_vuc),
                loi -> { if (isAdded()) Toast.makeText(requireContext(), loi, Toast.LENGTH_SHORT).show(); });
        btnThemBangCap.setOnClickListener(v -> moBangCap(-1));
        btnChonGiayTo.setOnClickListener(v -> chonGiayTo());
        ivGiayTo.setOnClickListener(v -> { if (giayToUrl != null) XemAnh.mo(requireContext(), giayToUrl); });
        btnGui.setOnClickListener(v -> hoiGui());

        veBangCap();
        taiTaiKhoan();
    }

    // 1. Tài khoản → 2. Hồ sơ (chưa có hồ sơ thì để trống cho thợ điền)
    private void taiTaiKhoan() {
        stateView.showLoading();
        ApiClient.get(requireContext()).create(AuthApi.class).toi().enqueue(new Callback<NguoiDung>() {
            @Override
            public void onResponse(@NonNull Call<NguoiDung> call, @NonNull Response<NguoiDung> res) {
                if (!isAdded()) return;
                if (!res.isSuccessful() || res.body() == null) {
                    stateView.showError(LoiApiHelper.thongBao(res));
                    return;
                }
                NguoiDung nd = res.body();
                tvHoTen.setText(nd.hoTen);
                tvLienHe.setText(nd.email + (nd.sdt != null ? " · " + nd.sdt : ""));
                taiHoSo();
            }

            @Override
            public void onFailure(@NonNull Call<NguoiDung> call, @NonNull Throwable t) {
                if (isAdded()) stateView.showError(LoiApiHelper.LOI_MANG);
            }
        });
    }

    private void taiHoSo() {
        api.layCuaToi().enqueue(new Callback<HoSoTho>() {
            @Override
            public void onResponse(@NonNull Call<HoSoTho> call, @NonNull Response<HoSoTho> res) {
                if (!isAdded()) return;
                if (res.isSuccessful() && res.body() != null) {
                    hienHoSo(res.body());
                } else if (res.code() != 404) {   // 404 = chưa có hồ sơ: để form trống
                    stateView.showError(LoiApiHelper.thongBao(res));
                    return;
                }
                stateView.showContent();
            }

            @Override
            public void onFailure(@NonNull Call<HoSoTho> call, @NonNull Throwable t) {
                if (isAdded()) stateView.showError(LoiApiHelper.LOI_MANG);
            }
        });
    }

    private void hienHoSo(HoSoTho hs) {
        tvTrangThai.setVisibility(View.VISIBLE);
        Phieu.nhan(tvTrangThai, HangSo.tenHienThi(hs.trangThaiDuyet), hs.trangThaiDuyet);
        boolean biTuChoi = HangSo.TrangThaiDuyet.TU_CHOI.equals(hs.trangThaiDuyet) && hs.lyDoTuChoi != null;
        tvLyDo.setVisibility(biTuChoi ? View.VISIBLE : View.GONE);
        tvLyDo.setText(biTuChoi ? "Lý do từ chối: " + hs.lyDoTuChoi : "");

        List<Integer> ngheIds = new ArrayList<>();
        if (hs.nghe != null) for (DanhMuc dm : hs.nghe) ngheIds.add(dm.getId());
        chon.chonSan(ngheIds, hs.khuVucId);
        datChu(tilKinhNghiem, String.valueOf(hs.kinhNghiemNam));
        datChu(tilGioiThieu, hs.gioiThieu);

        bangCap.clear();
        if (hs.bangCap != null) bangCap.addAll(hs.bangCap);
        veBangCap();
        giayToUrl = hs.giayToUrl;
        hienGiayTo();
    }

    // ---------------------------------------------------------------- bằng cấp

    private void veBangCap() {
        dsBangCap.removeAllViews();
        for (int i = 0; i < bangCap.size(); i++) {
            final int viTri = i;
            View the = TheBangCap.tao(dsBangCap, bangCap.get(i));
            the.setOnClickListener(v -> moBangCap(viTri));
            dsBangCap.addView(the);
        }
        tvBangCapRong.setVisibility(bangCap.isEmpty() ? View.VISIBLE : View.GONE);
        btnThemBangCap.setVisibility(bangCap.size() < BANG_CAP_TOI_DA ? View.VISIBLE : View.GONE);
    }

    // viTri = -1: thêm mới
    private void moBangCap(int viTri) {
        BangCap cu = viTri >= 0 ? bangCap.get(viTri) : null;
        BottomSheetDialog hop = new BottomSheetDialog(requireContext());
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.sheet_bang_cap, null, false);
        hop.setContentView(v);
        hop.getBehavior().setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
        hop.getBehavior().setSkipCollapsed(true);

        ((TextView) v.findViewById(R.id.tv_tieu_de)).setText(cu == null ? R.string.bc_tieu_de_them : R.string.bc_tieu_de_sua);
        ChipGroup nhomLoai = v.findViewById(R.id.nhom_loai);
        for (String loai : HangSo.LOAI_BANG_CAP) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_chon, nhomLoai, false);
            chip.setId(View.generateViewId());
            chip.setText(HangSo.tenHienThi(loai));
            chip.setTag(loai);
            nhomLoai.addView(chip);
            if (loai.equals(cu != null ? cu.loai : HangSo.LOAI_BANG_CAP[0])) chip.setChecked(true);
        }
        TextInputLayout tilTen = v.findViewById(R.id.til_ten);
        TextInputLayout tilNoiCap = v.findViewById(R.id.til_noi_cap);
        TextInputLayout tilNam = v.findViewById(R.id.til_nam);
        ImageView ivAnh = v.findViewById(R.id.iv_anh);
        View dangTai = v.findViewById(R.id.dang_tai);
        Button btnChonAnh = v.findViewById(R.id.btn_chon_anh);
        Button btnLuu = v.findViewById(R.id.btn_luu);
        Button btnXoa = v.findViewById(R.id.btn_xoa);
        final String[] anhUrl = {cu != null ? cu.anhUrl : null};

        if (cu != null) {
            datChu(tilTen, cu.ten);
            datChu(tilNoiCap, cu.noiCap);
            datChu(tilNam, cu.namCap != null ? String.valueOf(cu.namCap) : null);
        }
        hienAnh(ivAnh, anhUrl[0]);
        btnChonAnh.setText(anhUrl[0] != null ? R.string.th_doi_anh : R.string.th_chon_anh);
        btnXoa.setVisibility(cu != null ? View.VISIBLE : View.GONE);

        btnChonAnh.setOnClickListener(b -> taiAnh.chon(() -> isAdded() && hop.isShowing(),
                () -> { dangTai.setVisibility(View.VISIBLE); btnLuu.setEnabled(false); btnChonAnh.setEnabled(false); },
                url -> {
                    anhUrl[0] = url;
                    dangTai.setVisibility(View.GONE);
                    btnLuu.setEnabled(true);
                    btnChonAnh.setEnabled(true);
                    btnChonAnh.setText(R.string.th_doi_anh);
                    hienAnh(ivAnh, url);
                },
                loi -> {
                    dangTai.setVisibility(View.GONE);
                    btnLuu.setEnabled(true);
                    btnChonAnh.setEnabled(true);
                    Toast.makeText(requireContext(), loi, Toast.LENGTH_LONG).show();
                }));
        ivAnh.setOnClickListener(b -> { if (anhUrl[0] != null) XemAnh.mo(requireContext(), anhUrl[0]); });

        btnXoa.setOnClickListener(b -> {
            bangCap.remove(viTri);
            veBangCap();
            hop.dismiss();
        });
        btnLuu.setOnClickListener(b -> {
            tilTen.setError(null);
            tilNam.setError(null);
            String ten = chu(tilTen);
            String namChu = chu(tilNam);
            int namNay = Calendar.getInstance().get(Calendar.YEAR);
            Integer nam = namChu.isEmpty() ? null : Integer.valueOf(namChu);   // ô chỉ nhận số, tối đa 4 chữ số
            boolean dung = true;
            if (ten.isEmpty()) { tilTen.setError("Nhập tên"); dung = false; }
            if (nam != null && (nam < 1950 || nam > namNay)) { tilNam.setError("1950–" + namNay); dung = false; }
            if (!dung) return;

            BangCap bc = new BangCap();
            Chip chipChon = nhomLoai.findViewById(nhomLoai.getCheckedChipId());
            bc.loai = (String) chipChon.getTag();
            bc.ten = ten;
            bc.noiCap = chu(tilNoiCap).isEmpty() ? null : chu(tilNoiCap);
            bc.namCap = nam;
            bc.anhUrl = anhUrl[0];
            if (cu != null) bangCap.set(viTri, bc);
            else bangCap.add(bc);
            veBangCap();
            hop.dismiss();
        });
        hop.show();
    }

    // Luôn CENTER: ảnh thật đã được Glide cắt (centerCrop) vừa khít ô; icon 24dp (chưa có ảnh / link hỏng)
    // nằm giữa ô đúng cỡ. Không dùng padding: với ShapeableImageView, padding làm khung bo góc co lại theo.
    private static void hienAnh(ImageView iv, @Nullable String url) {
        iv.setScaleType(ImageView.ScaleType.CENTER);
        if (url == null) {
            Glide.with(iv).clear(iv);
            iv.setImageResource(R.drawable.ic_anh);
        } else {
            Glide.with(iv).load(url).centerCrop().error(R.drawable.ic_anh).into(iv);
        }
    }

    // ---------------------------------------------------------------- giấy tờ tùy thân

    private void chonGiayTo() {
        taiAnh.chon(this::isAdded,
                () -> { dangTaiGiayTo.setVisibility(View.VISIBLE); btnChonGiayTo.setEnabled(false); btnGui.setEnabled(false); },
                url -> {
                    giayToUrl = url;
                    dangTaiGiayTo.setVisibility(View.GONE);
                    btnChonGiayTo.setEnabled(true);
                    btnGui.setEnabled(true);
                    hienGiayTo();
                },
                loi -> {
                    dangTaiGiayTo.setVisibility(View.GONE);
                    btnChonGiayTo.setEnabled(true);
                    btnGui.setEnabled(true);
                    Toast.makeText(requireContext(), loi, Toast.LENGTH_LONG).show();
                });
    }

    private void hienGiayTo() {
        boolean co = giayToUrl != null && !giayToUrl.isEmpty();
        btnChonGiayTo.setText(co ? R.string.th_doi_anh : R.string.th_chon_anh);
        hienAnh(ivGiayTo, co ? giayToUrl : null);
    }

    // ---------------------------------------------------------------- gửi

    private void hoiGui() {
        tilKinhNghiem.setError(null);
        tilGioiThieu.setError(null);
        String chuKn = chu(tilKinhNghiem);
        int kinhNghiem = chuKn.isEmpty() ? 0 : Integer.parseInt(chuKn);   // ô chỉ nhận số, tối đa 2 chữ số
        if (kinhNghiem > KINH_NGHIEM_TOI_DA) {
            tilKinhNghiem.setError("Từ 0 đến " + KINH_NGHIEM_TOI_DA + " năm");
            return;
        }
        if (!chon.daNapXong()) {
            Toast.makeText(requireContext(), "Chờ tải xong danh sách nghề và khu vực", Toast.LENGTH_SHORT).show();
            return;
        }
        if (chon.ngheIds().isEmpty()) {
            Toast.makeText(requireContext(), "Chọn ít nhất 1 nghề", Toast.LENGTH_SHORT).show();
            return;
        }
        XacNhanDialog.hoi(requireContext(), "Gửi hồ sơ?",
                "Hồ sơ sẽ chờ quản trị duyệt lại. Trong lúc chờ, bạn chưa được giao việc mới.", "Gửi",
                () -> gui(kinhNghiem));
    }

    private void gui(int kinhNghiem) {
        Map<String, Object> body = new HashMap<>();
        body.put("nghe_ids", chon.ngheIds());
        body.put("khu_vuc_id", chon.khuVucId());
        body.put("kinh_nghiem_nam", kinhNghiem);
        // Chuỗi rỗng = xóa (Gson bỏ qua giá trị null, server sẽ hiểu là "giữ nguyên")
        body.put("gioi_thieu", chu(tilGioiThieu));
        body.put("giay_to_url", giayToUrl == null ? "" : giayToUrl);
        body.put("bang_cap", bangCap);

        btnGui.setEnabled(false);
        api.guiHoSo(body).enqueue(new Callback<HoSoTho>() {
            @Override
            public void onResponse(@NonNull Call<HoSoTho> call, @NonNull Response<HoSoTho> res) {
                if (!isAdded()) return;
                btnGui.setEnabled(true);
                if (res.isSuccessful() && res.body() != null) {
                    hienHoSo(res.body());
                    Toast.makeText(requireContext(), "Đã gửi hồ sơ, chờ quản trị duyệt", Toast.LENGTH_LONG).show();
                    return;
                }
                LoiApiHelper.Loi loi = LoiApiHelper.doc(res);
                if ("gioi_thieu".equals(loi.truong)) tilGioiThieu.setError(loi.thongBao);
                else if ("kinh_nghiem_nam".equals(loi.truong)) tilKinhNghiem.setError(loi.thongBao);
                else Toast.makeText(requireContext(), loi.thongBao, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(@NonNull Call<HoSoTho> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                btnGui.setEnabled(true);
                Toast.makeText(requireContext(), LoiApiHelper.LOI_MANG, Toast.LENGTH_LONG).show();
            }
        });
    }

    private static void datChu(TextInputLayout til, @Nullable String chu) {
        EditText et = til.getEditText();
        if (et != null) et.setText(chu == null ? "" : chu);
    }

    private static String chu(TextInputLayout til) {
        return til.getEditText() == null || til.getEditText().getText() == null
                ? "" : til.getEditText().getText().toString().trim();
    }
}

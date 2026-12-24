package com.ctrlcctrlv.homeserve.ui.admin.hosotho;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.GoiApi;
import com.ctrlcctrlv.homeserve.common.HangSo;
import com.ctrlcctrlv.homeserve.common.NgayVN;
import com.ctrlcctrlv.homeserve.common.StateView;
import com.ctrlcctrlv.homeserve.common.TheAdapter;
import com.ctrlcctrlv.homeserve.common.TheBangCap;
import com.ctrlcctrlv.homeserve.common.XacNhanDialog;
import com.ctrlcctrlv.homeserve.common.XemAnh;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.HoSoThoApi;
import com.ctrlcctrlv.homeserve.data.model.BangCap;
import com.ctrlcctrlv.homeserve.data.model.HoSoTho;
import com.bumptech.glide.Glide;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;

// Duyệt → Hồ sơ thợ. Lọc Chờ duyệt / Đã duyệt / Từ chối (mặc định Chờ duyệt).
// Bấm 1 hồ sơ chờ duyệt: xem đủ nghề, khu vực, kinh nghiệm, chứng chỉ, giấy tờ → Duyệt hoặc Từ chối (bắt buộc lý do).
// Chỉ thợ ĐÃ DUYỆT mới hiện trong "thợ phù hợp" ở Bàn phân việc.
public class HoSoThoFragment extends Fragment {

    private HoSoThoApi api;
    private StateView stateView;
    private TheAdapter<HoSoTho> adapter;
    private String trangThai = HangSo.TrangThaiDuyet.CHO_DUYET;
    private Call<List<HoSoTho>> dangTai;

    public HoSoThoFragment() {
        super(R.layout.fragment_admin_hosotho);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        api = ApiClient.get(requireContext()).create(HoSoThoApi.class);
        stateView = view.findViewById(R.id.state_view);
        stateView.setOnThuLai(this::taiDanhSach);

        adapter = new TheAdapter<>(hs -> new TheAdapter.Dong(
                hs.hoTen,
                HangSo.tenHienThi(hs.trangThaiDuyet),
                hs.tenNghe + " · " + hs.tenKhuVuc + " · " + hs.kinhNghiemNam + " năm kinh nghiệm",
                "Gửi lúc " + NgayVN.hien(hs.taoLuc)
                        + (hs.bangCap != null && !hs.bangCap.isEmpty() ? " · " + hs.bangCap.size() + " bằng cấp" : "")),
                this::moHoSo);
        ((RecyclerView) view.findViewById(R.id.rv_danh_sach)).setAdapter(adapter);

        ChipGroup loc = view.findViewById(R.id.nhom_loc);
        loc.setOnCheckedStateChangeListener((nhom, ids) -> {
            if (ids.isEmpty()) return;
            int id = ids.get(0);
            if (id == R.id.chip_da_duyet) trangThai = HangSo.TrangThaiDuyet.DA_DUYET;
            else if (id == R.id.chip_tu_choi) trangThai = HangSo.TrangThaiDuyet.TU_CHOI;
            else trangThai = HangSo.TrangThaiDuyet.CHO_DUYET;
            taiDanhSach();
        });

        taiDanhSach();
    }

    private void taiDanhSach() {
        if (dangTai != null) dangTai.cancel();   // đổi bộ lọc liên tục: bỏ lượt cũ
        dangTai = GoiApi.napDanhSach(this::isAdded, api.layDanhSach(trangThai), stateView, adapter,
                "Không có hồ sơ nào " + HangSo.tenHienThi(trangThai).toLowerCase(Locale.ROOT));
    }

    private void moHoSo(HoSoTho hs) {
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_ho_so_tho, null);

        // Thông tin chữ: mỗi dòng là "nhãn nhỏ + giá trị", ô trống thì bỏ qua
        LinearLayout thongTin = v.findViewById(R.id.ds_thong_tin);
        themDong(thongTin, "Nghề", hs.tenNghe);
        themDong(thongTin, "Khu vực", hs.tenKhuVuc);
        themDong(thongTin, "Kinh nghiệm", hs.kinhNghiemNam + " năm");
        themDong(thongTin, "Liên hệ", hs.sdt == null || hs.sdt.isEmpty() ? hs.email : hs.email + " · " + hs.sdt);
        themDong(thongTin, "Giới thiệu", hs.gioiThieu);
        themDong(thongTin, "Lý do từ chối", hs.lyDoTuChoi);

        // Bằng cấp: thẻ có ảnh nhỏ, bấm để xem ảnh to.
        // Hồ sơ cũ chỉ có 1 link chung_chi_url → hiện thành 1 thẻ "Chứng chỉ nghề".
        List<BangCap> ds = hs.bangCap != null ? hs.bangCap : new ArrayList<>();
        if (ds.isEmpty() && hs.chungChiUrl != null && !hs.chungChiUrl.isEmpty()) {
            BangCap cu = new BangCap();
            cu.loai = "CHUNG_CHI";
            cu.ten = "Chứng chỉ nghề";
            cu.anhUrl = hs.chungChiUrl;
            ds = Collections.singletonList(cu);   // List.of cần Android 11, app chạy từ Android 7
        }
        LinearLayout dsBangCap = v.findViewById(R.id.ds_bang_cap);
        for (BangCap bc : ds) {
            View the = TheBangCap.tao(dsBangCap, bc);
            if (bc.anhUrl != null && !bc.anhUrl.isEmpty()) {
                the.setOnClickListener(x -> XemAnh.mo(requireContext(), bc.anhUrl));
            }
            dsBangCap.addView(the);
        }
        v.findViewById(R.id.tv_bang_cap_rong).setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);

        // Giấy tờ tùy thân: chỉ quản trị thấy (server không gửi cho khách)
        ImageView ivGiayTo = v.findViewById(R.id.iv_giay_to);
        boolean coGiayTo = hs.giayToUrl != null && !hs.giayToUrl.isEmpty();
        ivGiayTo.setVisibility(coGiayTo ? View.VISIBLE : View.GONE);
        v.findViewById(R.id.tv_giay_to_rong).setVisibility(coGiayTo ? View.GONE : View.VISIBLE);
        if (coGiayTo) {
            // ImageView để CENTER (trong XML): ảnh đã cắt vừa ô; link hỏng thì icon 24dp giữa ô
            Glide.with(ivGiayTo).load(hs.giayToUrl).centerCrop().error(R.drawable.ic_anh).into(ivGiayTo);
            ivGiayTo.setOnClickListener(x -> XemAnh.mo(requireContext(), hs.giayToUrl));
        }

        MaterialAlertDialogBuilder hop = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(hs.hoTen)
                .setView(v);
        // Server chỉ cho đổi hồ sơ đang chờ duyệt (đã duyệt / từ chối rồi thì 409)
        if (HangSo.TrangThaiDuyet.CHO_DUYET.equals(hs.trangThaiDuyet)) {
            hop.setPositiveButton("Duyệt", (d, i) -> gui(hs, HangSo.TrangThaiDuyet.DA_DUYET, null))
                    .setNegativeButton("Từ chối", (d, i) -> XacNhanDialog.nhapChu(requireContext(),
                            "Từ chối hồ sơ " + hs.hoTen + "?", "Lý do từ chối", "Từ chối",
                            lyDo -> gui(hs, HangSo.TrangThaiDuyet.TU_CHOI, lyDo)))
                    .setNeutralButton("Đóng", null);
        } else {
            hop.setPositiveButton("Đóng", null);
        }
        hop.show();
    }

    private void gui(HoSoTho hs, String trangThaiMoi, @Nullable String lyDo) {
        Map<String, Object> body = new HashMap<>();
        body.put("trang_thai_duyet", trangThaiMoi);
        if (lyDo != null) body.put("ly_do_tu_choi", lyDo);
        GoiApi.guiLenh(requireContext(), this::isAdded, api.duyet(hs.id, body),
                HangSo.TrangThaiDuyet.DA_DUYET.equals(trangThaiMoi) ? "Đã duyệt " + hs.hoTen : "Đã từ chối " + hs.hoTen,
                this::taiDanhSach);
    }

    // 1 dòng thông tin: nhãn nhỏ màu phụ ở trên, giá trị cỡ thường ở dưới. Giá trị trống thì không thêm.
    private void themDong(LinearLayout cha, String nhan, @Nullable String giaTri) {
        if (giaTri == null || giaTri.trim().isEmpty()) return;
        TextView tvNhan = new TextView(requireContext());
        tvNhan.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelMedium);
        tvNhan.setTextColor(MaterialColors.getColor(cha, com.google.android.material.R.attr.colorOnSurfaceVariant));
        tvNhan.setText(nhan);
        if (cha.getChildCount() > 0) {
            tvNhan.setPadding(0, Math.round(12 * getResources().getDisplayMetrics().density), 0, 0);
        }
        TextView tvGiaTri = new TextView(requireContext());
        tvGiaTri.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyLarge);
        tvGiaTri.setTextColor(MaterialColors.getColor(cha, com.google.android.material.R.attr.colorOnSurface));
        tvGiaTri.setText(giaTri);
        cha.addView(tvNhan);
        cha.addView(tvGiaTri);
    }
}

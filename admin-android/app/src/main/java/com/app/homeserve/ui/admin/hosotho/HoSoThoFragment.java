package com.app.homeserve.ui.admin.hosotho;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.app.homeserve.R;
import com.app.homeserve.common.GoiApi;
import com.app.homeserve.common.HangSo;
import com.app.homeserve.common.NgayVN;
import com.app.homeserve.common.StateView;
import com.app.homeserve.common.TheAdapter;
import com.app.homeserve.common.XacNhanDialog;
import com.app.homeserve.data.api.ApiClient;
import com.app.homeserve.data.api.HoSoThoApi;
import com.app.homeserve.data.model.HoSoTho;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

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
                "Gửi lúc " + NgayVN.hien(hs.taoLuc)),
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
        String chiTiet = "Nghề: " + hs.tenNghe
                + "\nKhu vực: " + hs.tenKhuVuc
                + "\nKinh nghiệm: " + hs.kinhNghiemNam + " năm"
                + "\nEmail: " + hs.email
                + "\nSĐT: " + coHoacKhong(hs.sdt)
                + "\nChứng chỉ: " + coHoacKhong(hs.chungChiUrl)
                + "\nGiấy tờ tùy thân: " + coHoacKhong(hs.giayToUrl)
                + (hs.lyDoTuChoi != null ? "\nLý do từ chối: " + hs.lyDoTuChoi : "");

        MaterialAlertDialogBuilder hop = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(hs.hoTen)
                .setMessage(chiTiet);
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

    private static String coHoacKhong(@Nullable String chu) {
        return chu == null || chu.isEmpty() ? "chưa gửi" : chu;
    }
}

package com.ctrlcctrlv.homeserve.ui.admin.khieunai;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.GoiApi;
import com.ctrlcctrlv.homeserve.common.Phieu;
import com.ctrlcctrlv.homeserve.common.HangSo;
import com.ctrlcctrlv.homeserve.common.NgayVN;
import com.ctrlcctrlv.homeserve.common.StateView;
import com.ctrlcctrlv.homeserve.common.TheAdapter;
import com.ctrlcctrlv.homeserve.common.XacNhanDialog;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.KhieuNaiApi;
import com.ctrlcctrlv.homeserve.data.model.KhieuNai;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;

// Duyệt → Khiếu nại. Lọc Mới / Đang xử lý / Đã xử lý (mặc định Mới).
// Bấm 1 khiếu nại: đọc đủ nội dung →
//   "Đang xử lý": chỉ đổi trạng thái (báo cho mọi người là đã có người nhận xử lý)
//   "Ghi quyết định": nhập quyết định (bắt buộc) → Đã xử lý. Xử lý xong thì server không cho sửa nữa.
public class KhieuNaiFragment extends Fragment {

    private KhieuNaiApi api;
    private StateView stateView;
    private TheAdapter<KhieuNai> adapter;
    private String trangThai = HangSo.TrangThaiKhieuNai.MOI;
    private Call<List<KhieuNai>> dangTai;

    public KhieuNaiFragment() {
        super(R.layout.fragment_admin_khieunai);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        api = ApiClient.get(requireContext()).create(KhieuNaiApi.class);
        stateView = view.findViewById(R.id.state_view);
        stateView.setOnThuLai(this::taiDanhSach);

        adapter = new TheAdapter<>(kn -> new TheAdapter.Dong(
                Phieu.so(kn.yeuCauId) + " · " + kn.tenDichVu,
                HangSo.tenHienThi(kn.loai),
                kn.noiDung,
                "Khách " + kn.tenKhach + (kn.tenTho != null ? " · Thợ " + kn.tenTho : "") + " · " + NgayVN.hien(kn.taoLuc),
                HangSo.TrangThaiKhieuNai.MOI.equals(kn.trangThai)),
                this::moKhieuNai);
        ((RecyclerView) view.findViewById(R.id.rv_danh_sach)).setAdapter(adapter);

        ChipGroup loc = view.findViewById(R.id.nhom_loc);
        loc.setOnCheckedStateChangeListener((nhom, ids) -> {
            if (ids.isEmpty()) return;
            int id = ids.get(0);
            if (id == R.id.chip_dang_xu_ly) trangThai = HangSo.TrangThaiKhieuNai.DANG_XU_LY;
            else if (id == R.id.chip_da_xu_ly) trangThai = HangSo.TrangThaiKhieuNai.DA_XU_LY;
            else trangThai = HangSo.TrangThaiKhieuNai.MOI;
            taiDanhSach();
        });

        taiDanhSach();
    }

    private void taiDanhSach() {
        if (dangTai != null) dangTai.cancel();
        dangTai = GoiApi.napDanhSach(this::isAdded, api.layDanhSach(trangThai), stateView, adapter,
                "Không có khiếu nại nào " + HangSo.tenHienThi(trangThai).toLowerCase(Locale.ROOT));
    }

    private void moKhieuNai(KhieuNai kn) {
        String chiTiet = "Loại: " + HangSo.tenHienThi(kn.loai)
                + "\nKhách: " + kn.tenKhach
                + "\nThợ: " + (kn.tenTho != null ? kn.tenTho : "chưa có")
                + "\nGửi lúc: " + NgayVN.hien(kn.taoLuc)
                + "\n\n" + kn.noiDung
                + (kn.quyetDinh != null ? "\n\nQuyết định: " + kn.quyetDinh : "");

        MaterialAlertDialogBuilder hop = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Khiếu nại đơn #" + kn.yeuCauId)
                .setMessage(chiTiet);
        if (HangSo.TrangThaiKhieuNai.DA_XU_LY.equals(kn.trangThai)) {
            hop.setPositiveButton("Đóng", null);
        } else {
            hop.setPositiveButton("Ghi quyết định", (d, i) -> XacNhanDialog.nhapChu(requireContext(),
                            "Quyết định xử lý", "Ví dụ: hoàn 100.000 đ cho khách", "Lưu",
                            quyetDinh -> gui(kn, HangSo.TrangThaiKhieuNai.DA_XU_LY, quyetDinh)))
                    .setNegativeButton("Đóng", null);
            if (HangSo.TrangThaiKhieuNai.MOI.equals(kn.trangThai)) {
                hop.setNeutralButton("Đang xử lý", (d, i) -> gui(kn, HangSo.TrangThaiKhieuNai.DANG_XU_LY, null));
            }
        }
        hop.show();
    }

    private void gui(KhieuNai kn, String trangThaiMoi, @Nullable String quyetDinh) {
        Map<String, Object> body = new HashMap<>();
        body.put("trang_thai", trangThaiMoi);
        if (quyetDinh != null) body.put("quyet_dinh", quyetDinh);
        GoiApi.guiLenh(requireContext(), this::isAdded, api.quyetDinh(kn.id, body),
                "Đã chuyển sang " + HangSo.tenHienThi(trangThaiMoi).toLowerCase(Locale.ROOT), this::taiDanhSach);
    }
}

package com.app.homeserve.ui.admin.baogia;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.app.homeserve.R;
import com.app.homeserve.common.GoiApi;
import com.app.homeserve.common.HangSo;
import com.app.homeserve.common.Phieu;
import com.app.homeserve.common.NgayVN;
import com.app.homeserve.common.StateView;
import com.app.homeserve.common.TheAdapter;
import com.app.homeserve.common.TienTe;
import com.app.homeserve.common.XacNhanDialog;
import com.app.homeserve.data.api.ApiClient;
import com.app.homeserve.data.api.BaoGiaApi;
import com.app.homeserve.data.model.BaoGia;
import com.app.homeserve.ui.tho.baogia.TaoBaoGiaActivity;

// Duyệt → Báo giá (điểm nhấn ① của đề). Server tự đánh dấu dòng có đơn giá > giá trần;
// màn này liệt kê các dòng đó (chưa xem xét), hiện thợ đưa bao nhiêu so với giá trần.
// Bấm 1 dòng → xác nhận → "Đã xem xét" → dòng biến khỏi danh sách.
public class BaoGiaVuotTranFragment extends Fragment {

    private BaoGiaApi api;
    private StateView stateView;
    private TheAdapter<BaoGia> adapter;

    public BaoGiaVuotTranFragment() {
        super(R.layout.fragment_admin_baogia);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        api = ApiClient.get(requireContext()).create(BaoGiaApi.class);
        stateView = view.findViewById(R.id.state_view);
        stateView.setOnThuLai(this::taiDanhSach);
        adapter = new TheAdapter<>(bg -> new TheAdapter.Dong(
                Phieu.so(bg.yeuCauId) + " · " + bg.tenDichVu,
                chenhLech(bg),
                HangSo.tenHienThi(bg.loai != null ? bg.loai : "CONG_THO") + " · " + bg.hangMuc + ": "
                        + TaoBaoGiaActivity.dongSoLuong(bg) + " = " + TienTe.hien(bg.thanhTien)
                        + (bg.ghiChu != null && !bg.ghiChu.isEmpty() ? "\nGhi chú: " + bg.ghiChu : ""),
                "Giá trần " + TienTe.hien(bg.giaTran) + " · " + NgayVN.hien(bg.taoLuc),
                true),
                this::xemXet);
        ((RecyclerView) view.findViewById(R.id.rv_danh_sach)).setAdapter(adapter);
        taiDanhSach();
    }

    private void taiDanhSach() {
        GoiApi.napDanhSach(this::isAdded, api.layVuotTran(), stateView, adapter,
                "Không có báo giá vượt trần nào cần xem xét");
    }

    // "+30.000 đ (vượt 20%)": đơn giá thợ đưa so với giá trần của dịch vụ
    static String chenhLech(BaoGia bg) {
        long hon = bg.donGia - bg.giaTran;
        String phanTram = bg.giaTran > 0 ? " (vượt " + Math.round(hon * 100.0 / bg.giaTran) + "%)" : "";
        return "+" + TienTe.hien(hon) + phanTram;
    }

    private void xemXet(BaoGia bg) {
        XacNhanDialog.hoi(requireContext(), "Đã xem xét báo giá này?",
                bg.hangMuc + "\nThợ đưa " + TienTe.hien(bg.donGia) + ", giá trần " + TienTe.hien(bg.giaTran),
                "Đã xem xét",
                () -> GoiApi.guiLenh(requireContext(), this::isAdded, api.danhDauDaXemXet(bg.id),
                        "Đã đánh dấu xem xét", this::taiDanhSach));
    }
}

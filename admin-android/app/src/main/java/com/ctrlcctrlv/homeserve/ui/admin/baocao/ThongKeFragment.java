package com.ctrlcctrlv.homeserve.ui.admin.baocao;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.LoiApiHelper;
import com.ctrlcctrlv.homeserve.common.NgayVN;
import com.ctrlcctrlv.homeserve.common.StateView;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.BaoCaoApi;
import com.ctrlcctrlv.homeserve.data.model.BaoCao;
import com.github.mikephil.charting.charts.HorizontalBarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Tab con "Thống kê": 3 báo cáo của đề, mỗi báo cáo 1 biểu đồ MPAndroidChart.
//   ① Dịch vụ được đặt nhiều   → cột ngang    GET /bao-cao/dich-vu-pho-bien
//   ② Thời gian phản hồi        → 2 con số + đường theo ngày   GET /bao-cao/thoi-gian-phan-hoi
//   ③ Thợ bị khiếu nại nhiều    → cột ngang chồng theo loại    GET /bao-cao/tho-bi-khieu-nai
// Gọi 3 API cùng lúc; đủ cả 3 mới vẽ. Một cái lỗi thì báo lỗi cả màn + nút Thử lại.
public class ThongKeFragment extends Fragment {

    // Khoảng ngày lúc mới mở màn. Phải khớp chip đang "checked" trong fragment_bao_cao_thong_ke.xml.
    private static final int SO_NGAY_MAC_DINH = 90;
    // Số dịch vụ / số thợ tối đa hiện trên biểu đồ (server cho tối đa 50)
    private static final int SO_DONG_TOI_DA = 8;
    // Chiều cao mỗi thanh của biểu đồ ngang (dp). Biểu đồ cao = số thanh × số này.
    private static final int CAO_MOI_THANH_DP = 40;
    // Chiều cao khung biểu đồ khi không có dữ liệu (dp), chỉ đủ hiện câu thông báo
    private static final int CAO_KHI_TRONG_DP = 80;
    // Quá số điểm này thì không vẽ chấm tròn trên đường (90 ngày mà vẽ chấm thì rối)
    private static final int SO_DIEM_CO_CHAM = 31;

    private BaoCaoApi api;
    private StateView stateView;
    private TextView tvKhoangNgay, tvTongYeuCau, tvTongKhieuNai;
    private TextView tvTbPhanCong, tvPhuPhanCong, tvTbThoTraLoi, tvPhuThoTraLoi;
    private HorizontalBarChart bdDichVu, bdKhieuNai;
    private LineChart bdThoiGian;

    private int soNgay = SO_NGAY_MAC_DINH;
    // Mỗi lần tải tăng 1. Kết quả của lần tải CŨ (vd đã bấm sang khoảng ngày khác) về sau thì bỏ qua.
    private int luotTai = 0;
    private int soApiConCho;
    private BaoCao.DichVuPhoBien kqDichVu;
    private BaoCao.ThoiGianPhanHoi kqThoiGian;
    private BaoCao.ThoBiKhieuNai kqKhieuNai;

    public ThongKeFragment() {
        super(R.layout.fragment_bao_cao_thong_ke);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        api = ApiClient.get(requireContext()).create(BaoCaoApi.class);

        stateView = view.findViewById(R.id.state_view);
        tvKhoangNgay = view.findViewById(R.id.tv_khoang_ngay);
        tvTongYeuCau = view.findViewById(R.id.tv_tong_yeu_cau);
        tvTongKhieuNai = view.findViewById(R.id.tv_tong_khieu_nai);
        tvTbPhanCong = view.findViewById(R.id.tv_tb_phan_cong);
        tvPhuPhanCong = view.findViewById(R.id.tv_phu_phan_cong);
        tvTbThoTraLoi = view.findViewById(R.id.tv_tb_tho_tra_loi);
        tvPhuThoTraLoi = view.findViewById(R.id.tv_phu_tho_tra_loi);
        bdDichVu = view.findViewById(R.id.bd_dich_vu);
        bdThoiGian = view.findViewById(R.id.bd_thoi_gian);
        bdKhieuNai = view.findViewById(R.id.bd_khieu_nai);

        BieuDo.ganKieuTruc(bdDichVu);
        BieuDo.ganKieuTruc(bdThoiGian);
        BieuDo.ganKieuTruc(bdKhieuNai);
        bdDichVu.getLegend().setEnabled(false);   // chỉ 1 loại cột, không cần chú giải
        // Biểu đồ ngang vẽ dãy số trục ở phía trên → chú giải để ở dưới cho khỏi đè lên dãy số đó
        bdKhieuNai.getLegend().setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);

        stateView.setOnThuLai(this::taiDuLieu);

        ChipGroup nhomKhoang = view.findViewById(R.id.nhom_khoang_ngay);
        soNgay = soNgayCuaChip(nhomKhoang.getCheckedChipId());
        nhomKhoang.setOnCheckedStateChangeListener((nhom, cacId) -> {
            if (cacId.isEmpty()) return;
            soNgay = soNgayCuaChip(cacId.get(0));
            taiDuLieu();
        });

        taiDuLieu();
    }

    private static int soNgayCuaChip(int idChip) {
        if (idChip == R.id.chip_7_ngay) return 7;
        if (idChip == R.id.chip_30_ngay) return 30;
        if (idChip == R.id.chip_1_nam) return 365;
        return SO_NGAY_MAC_DINH;
    }

    private void taiDuLieu() {
        int luot = ++luotTai;
        soApiConCho = 3;
        kqDichVu = null;
        kqThoiGian = null;
        kqKhieuNai = null;
        stateView.showLoading();

        // "Từ" tính lùi (soNgay - 1) ngày để khoảng có đúng soNgay ngày, tính cả hôm nay
        String den = NgayVN.homNay();
        String tu = NgayVN.lui(den, soNgay - 1);

        api.dichVuPhoBien(tu, den, SO_DONG_TOI_DA).enqueue(new GoiLai<>(luot, kq -> kqDichVu = kq));
        api.thoiGianPhanHoi(tu, den).enqueue(new GoiLai<>(luot, kq -> kqThoiGian = kq));
        api.thoBiKhieuNai(tu, den, SO_DONG_TOI_DA).enqueue(new GoiLai<>(luot, kq -> kqKhieuNai = kq));
    }

    // Callback dùng chung cho 3 API: lưu kết quả, đủ 3 cái thì vẽ.
    private class GoiLai<T> implements Callback<T> {
        private final int luot;
        private final Consumer<T> luuKetQua;

        GoiLai(int luot, Consumer<T> luuKetQua) {
            this.luot = luot;
            this.luuKetQua = luuKetQua;
        }

        @Override
        public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
            if (!conDung(luot)) return;
            if (response.isSuccessful() && response.body() != null) {
                luuKetQua.accept(response.body());
                if (--soApiConCho == 0) veTatCa();
            } else {
                baoLoi(LoiApiHelper.thongBao(response));
            }
        }

        @Override
        public void onFailure(@NonNull Call<T> call, @NonNull Throwable t) {
            if (!conDung(luot)) return;
            baoLoi(LoiApiHelper.LOI_MANG);
        }
    }

    // Kết quả chỉ dùng được khi màn vẫn đang mở và là của lần tải mới nhất
    private boolean conDung(int luot) {
        return isAdded() && getView() != null && luot == luotTai;
    }

    private void baoLoi(String thongBao) {
        luotTai++;   // bỏ qua 2 API còn lại của lượt này, khỏi báo lỗi nhiều lần
        stateView.showError(thongBao);
    }

    private void veTatCa() {
        tvKhoangNgay.setText("Từ " + NgayVN.ngayDayDu(kqDichVu.tu) + " đến " + NgayVN.ngayDayDu(kqDichVu.den));
        // Hiện nội dung TRƯỚC rồi mới vẽ: biểu đồ cần đã hiện trên màn thì mới đo được kích thước
        stateView.showContent();
        veDichVu(kqDichVu);
        veThoiGian(kqThoiGian);
        veKhieuNai(kqKhieuNai);
    }

    // ① Mỗi dịch vụ 1 thanh ngang. Dịch vụ nhiều nhất nằm TRÊN CÙNG.
    private void veDichVu(BaoCao.DichVuPhoBien kq) {
        List<BaoCao.DongDichVu> ds = kq.duLieu != null ? kq.duLieu : Collections.emptyList();
        tvTongYeuCau.setText(kq.tongYeuCau + " yêu cầu trong khoảng này");
        if (ds.isEmpty()) {
            datChieuCao(bdDichVu, CAO_KHI_TRONG_DP);
            BieuDo.trong(bdDichVu, "Chưa có yêu cầu nào trong khoảng này");
            return;
        }

        // Biểu đồ ngang vẽ x = 0 ở DƯỚI cùng, nên đảo thứ tự: dòng đầu danh sách (nhiều nhất) → x lớn nhất
        int n = ds.size();
        List<BarEntry> diem = new ArrayList<>();
        String[] nhan = new String[n];
        for (int x = 0; x < n; x++) {
            BaoCao.DongDichVu d = ds.get(n - 1 - x);
            diem.add(new BarEntry(x, d.soYeuCau));
            nhan[x] = d.tenDichVu;
        }

        BarDataSet tap = new BarDataSet(diem, "Số yêu cầu");
        tap.setColor(BieuDo.mau(bdDichVu, androidx.appcompat.R.attr.colorPrimary));
        tap.setValueTextColor(BieuDo.mauChu(bdDichVu));
        tap.setValueTextSize(BieuDo.CO_CHU);
        tap.setValueFormatter(BieuDo.SO_NGUYEN);
        BarData data = new BarData(tap);
        data.setBarWidth(0.6f);

        bdDichVu.getXAxis().setValueFormatter(new IndexAxisValueFormatter(nhan));
        bdDichVu.getXAxis().setLabelCount(n);
        datChieuCao(bdDichVu, CAO_MOI_THANH_DP * n);
        bdDichVu.setData(data);
        bdDichVu.animateY(BieuDo.THOI_GIAN_HIEU_UNG_MS);
    }

    // ② Hai con số trung bình + 2 đường theo ngày. Ngày không có dữ liệu (trung bình = null) thì bỏ qua.
    private void veThoiGian(BaoCao.ThoiGianPhanHoi kq) {
        BaoCao.TongQuan tq = kq.tongQuan;
        tvTbPhanCong.setText(BieuDo.phut(tq.tbPhutPhanCong));
        // 2 dòng riêng: cột chỉ rộng nửa màn hình, gộp 1 dòng thì bị ngắt giữa chữ "chưa phân / công"
        tvPhuPhanCong.setText(tq.soYeuCauDaPhanCong + " yêu cầu\n" + tq.soYeuCauChuaPhanCong + " chưa phân công");
        tvTbThoTraLoi.setText(BieuDo.phut(tq.tbPhutThoTraLoi));
        tvPhuThoTraLoi.setText(tq.soLuotThoTraLoi + " lượt\n" + tq.soLuotThoChuaTraLoi + " chưa trả lời");

        List<BaoCao.NgayPhanHoi> ngay = kq.theoNgay != null ? kq.theoNgay : Collections.emptyList();
        List<Entry> phanCong = new ArrayList<>();
        List<Entry> thoTraLoi = new ArrayList<>();
        String[] nhan = new String[ngay.size()];
        for (int i = 0; i < ngay.size(); i++) {
            BaoCao.NgayPhanHoi n = ngay.get(i);
            nhan[i] = NgayVN.ngayNgan(n.ngay);
            if (n.tbPhutPhanCong != null) phanCong.add(new Entry(i, n.tbPhutPhanCong.floatValue()));
            if (n.tbPhutThoTraLoi != null) thoTraLoi.add(new Entry(i, n.tbPhutThoTraLoi.floatValue()));
        }
        if (phanCong.isEmpty() && thoTraLoi.isEmpty()) {
            BieuDo.trong(bdThoiGian, "Chưa có phân công nào trong khoảng này");
            return;
        }

        LineData data = new LineData();
        if (!phanCong.isEmpty()) {
            data.addDataSet(duong(phanCong, "Phân công (phút)", androidx.appcompat.R.attr.colorPrimary));
        }
        if (!thoTraLoi.isEmpty()) {
            data.addDataSet(duong(thoTraLoi, "Thợ trả lời (phút)", com.google.android.material.R.attr.colorTertiary));
        }

        bdThoiGian.getXAxis().setValueFormatter(new IndexAxisValueFormatter(nhan));
        bdThoiGian.getXAxis().setLabelCount(5);
        bdThoiGian.setData(data);
        bdThoiGian.animateX(BieuDo.THOI_GIAN_HIEU_UNG_MS);
    }

    private LineDataSet duong(List<Entry> diem, String ten, int thuocTinhMau) {
        int mau = BieuDo.mau(bdThoiGian, thuocTinhMau);
        LineDataSet d = new LineDataSet(diem, ten);
        d.setColor(mau);
        d.setLineWidth(2f);
        d.setDrawValues(false);
        boolean itDiem = diem.size() <= SO_DIEM_CO_CHAM;
        d.setDrawCircles(itDiem);
        d.setCircleColor(mau);
        d.setCircleRadius(3f);
        d.setDrawCircleHole(false);
        return d;
    }

    // ③ Mỗi thợ 1 thanh ngang, chia màu theo loại khiếu nại. Thợ bị nhiều nhất nằm trên cùng.
    private void veKhieuNai(BaoCao.ThoBiKhieuNai kq) {
        List<BaoCao.DongKhieuNai> ds = kq.duLieu != null ? kq.duLieu : Collections.emptyList();
        tvTongKhieuNai.setText(kq.tongKhieuNai + " khiếu nại trong khoảng này");
        if (ds.isEmpty()) {
            datChieuCao(bdKhieuNai, CAO_KHI_TRONG_DP);
            BieuDo.trong(bdKhieuNai, "Không có khiếu nại nào trong khoảng này");
            return;
        }

        int n = ds.size();
        List<BarEntry> diem = new ArrayList<>();
        String[] nhan = new String[n];
        for (int x = 0; x < n; x++) {
            BaoCao.DongKhieuNai d = ds.get(n - 1 - x);
            // Thứ tự 4 phần phải khớp thứ tự màu và tên trong chú giải bên dưới
            diem.add(new BarEntry(x, new float[]{d.soGiaVuotTran, d.soChatLuong, d.soThaiDo, d.soKhac}));
            nhan[x] = d.hoTen;
        }

        BarDataSet tap = new BarDataSet(diem, "");
        tap.setColors(
                BieuDo.mau(bdKhieuNai, androidx.appcompat.R.attr.colorError),
                BieuDo.mau(bdKhieuNai, androidx.appcompat.R.attr.colorPrimary),
                BieuDo.mau(bdKhieuNai, com.google.android.material.R.attr.colorTertiary),
                BieuDo.mau(bdKhieuNai, com.google.android.material.R.attr.colorOutline));
        tap.setStackLabels(new String[]{"Giá vượt trần", "Chất lượng", "Thái độ", "Khác"});
        tap.setDrawValues(false);
        BarData data = new BarData(tap);
        data.setBarWidth(0.6f);

        bdKhieuNai.getXAxis().setValueFormatter(new IndexAxisValueFormatter(nhan));
        bdKhieuNai.getXAxis().setLabelCount(n);
        // Cộng thêm chỗ cho dòng chú giải màu ở trên
        datChieuCao(bdKhieuNai, CAO_MOI_THANH_DP * n + 32);
        bdKhieuNai.setData(data);
        bdKhieuNai.animateY(BieuDo.THOI_GIAN_HIEU_UNG_MS);
    }

    private void datChieuCao(View v, int dp) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        lp.height = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                getResources().getDisplayMetrics());
        v.setLayoutParams(lp);
    }
}

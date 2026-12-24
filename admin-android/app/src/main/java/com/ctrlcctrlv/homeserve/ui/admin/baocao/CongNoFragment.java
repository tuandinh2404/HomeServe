package com.ctrlcctrlv.homeserve.ui.admin.baocao;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.LoiApiHelper;
import com.ctrlcctrlv.homeserve.common.StateView;
import com.ctrlcctrlv.homeserve.common.TienTe;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.BaoCaoApi;
import com.ctrlcctrlv.homeserve.data.model.CongNo;
import com.google.android.material.materialswitch.MaterialSwitch;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Tab con "Công nợ": mọi thợ + số hoa hồng còn nợ sàn (GET /cong-no).
// Bấm 1 thợ → ChiTietCongNoActivity. Ở đó ghi nộp tiền xong thì quay lại đây tải lại danh sách.
public class CongNoFragment extends Fragment implements CongNoAdapter.Listener {

    private BaoCaoApi api;
    private StateView stateView;
    private TextView tvTongConNo;
    private MaterialSwitch swChiConNo;
    private CongNoAdapter adapter;
    // Lần tải mới nhất; kết quả của lần cũ hơn (vd bật/tắt công tắc liên tục) thì bỏ qua
    private int luotTai = 0;

    // Mở màn chi tiết và nhận kết quả: RESULT_OK = đã ghi nộp → số liệu đổi → tải lại
    private final ActivityResultLauncher<Intent> moChiTiet = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            kq -> {
                if (kq.getResultCode() == Activity.RESULT_OK && getView() != null) taiDanhSach();
            });

    public CongNoFragment() {
        super(R.layout.fragment_bao_cao_cong_no);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        api = ApiClient.get(requireContext()).create(BaoCaoApi.class);
        stateView = view.findViewById(R.id.state_view);
        tvTongConNo = view.findViewById(R.id.tv_tong_con_no);
        swChiConNo = view.findViewById(R.id.sw_chi_con_no);

        RecyclerView rv = view.findViewById(R.id.rv_cong_no);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new CongNoAdapter(this);
        rv.setAdapter(adapter);

        stateView.setOnThuLai(this::taiDanhSach);
        swChiConNo.setOnCheckedChangeListener((nut, bat) -> taiDanhSach());

        taiDanhSach();
    }

    private void taiDanhSach() {
        int luot = ++luotTai;
        stateView.showLoading();
        // Công tắc bật → ?conNo=true (chỉ thợ còn nợ); tắt → null = không gửi tham số = mọi thợ
        Boolean chiConNo = swChiConNo.isChecked() ? Boolean.TRUE : null;

        api.danhSachCongNo(chiConNo).enqueue(new Callback<CongNo.DanhSach>() {
            @Override
            public void onResponse(@NonNull Call<CongNo.DanhSach> call, @NonNull Response<CongNo.DanhSach> response) {
                if (!isAdded() || getView() == null || luot != luotTai) return;
                if (response.isSuccessful() && response.body() != null) {
                    CongNo.DanhSach ds = response.body();
                    tvTongConNo.setText(TienTe.hien(ds.tongConNo));
                    adapter.submitList(ds.duLieu);
                    if (ds.duLieu == null || ds.duLieu.isEmpty()) {
                        stateView.showEmpty(swChiConNo.isChecked()
                                ? "Không thợ nào còn nợ hoa hồng"
                                : "Chưa có thợ nào");
                    } else {
                        stateView.showContent();
                    }
                } else {
                    stateView.showError(LoiApiHelper.thongBao(response));
                }
            }

            @Override
            public void onFailure(@NonNull Call<CongNo.DanhSach> call, @NonNull Throwable t) {
                if (!isAdded() || getView() == null || luot != luotTai) return;
                stateView.showError(LoiApiHelper.LOI_MANG);
            }
        });
    }

    @Override
    public void onBamTho(CongNo.Tho tho) {
        moChiTiet.launch(ChiTietCongNoActivity.taoIntent(requireContext(), tho.thoId, tho.hoTen));
    }
}

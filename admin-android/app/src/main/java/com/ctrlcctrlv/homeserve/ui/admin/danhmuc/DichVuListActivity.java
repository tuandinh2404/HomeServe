package com.ctrlcctrlv.homeserve.ui.admin.danhmuc;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.AnhDanhMuc;
import com.ctrlcctrlv.homeserve.common.GoiApi;
import com.ctrlcctrlv.homeserve.common.StateView;
import com.ctrlcctrlv.homeserve.common.TheAdapter;
import com.ctrlcctrlv.homeserve.common.TienTe;
import com.ctrlcctrlv.homeserve.common.XacNhanDialog;
import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.DanhMucApi;
import com.ctrlcctrlv.homeserve.data.model.DichVu;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

// Dịch vụ + bảng giá tham chiếu (giá sàn – giá trần) của 1 danh mục. Mở từ tab Danh mục.
// Thêm / Sửa → DichVuFormActivity. Xóa → hỏi lại (XacNhanDialog) rồi DELETE /dich-vu/{id}.
// Dịch vụ đã có đơn đặt thì server không cho xóa và báo lý do.
public class DichVuListActivity extends AppCompatActivity {

    private static final String EXTRA_DANH_MUC_ID = "danh_muc_id";
    private static final String EXTRA_TEN = "ten";

    public static Intent taoIntent(Context context, int danhMucId, String tenDanhMuc) {
        return new Intent(context, DichVuListActivity.class)
                .putExtra(EXTRA_DANH_MUC_ID, danhMucId)
                .putExtra(EXTRA_TEN, tenDanhMuc);
    }

    private int danhMucId;
    private DanhMucApi api;
    private StateView stateView;
    private TheAdapter<DichVu> adapter;

    // Form lưu xong (RESULT_OK) → tải lại danh sách
    private final ActivityResultLauncher<Intent> moForm = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), kq -> {
                if (kq.getResultCode() == RESULT_OK) taiDanhSach();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dich_vu_list);
        danhMucId = getIntent().getIntExtra(EXTRA_DANH_MUC_ID, 0);
        api = ApiClient.get(this).create(DanhMucApi.class);

        MaterialToolbar thanhTieuDe = findViewById(R.id.thanh_tieu_de);
        thanhTieuDe.setTitle(getIntent().getStringExtra(EXTRA_TEN));
        thanhTieuDe.setNavigationOnClickListener(v -> finish());

        stateView = findViewById(R.id.state_view);
        stateView.setOnThuLai(this::taiDanhSach);
        adapter = new TheAdapter<>(dv -> new TheAdapter.Dong(
                dv.ten,
                TienTe.khoang(dv.giaSan, dv.giaTran) + " / " + dv.donVi,
                dv.moTa,
                null),
                this::moDichVu);
        String tenDanhMuc = getIntent().getStringExtra(EXTRA_TEN);
        // Ảnh riêng quản trị đã tải lên; chưa có thì ảnh có sẵn của danh mục
        adapter.datAnh((iv, dv) -> AnhDanhMuc.hien(iv, dv.anhUrl, tenDanhMuc));
        ((RecyclerView) findViewById(R.id.rv_danh_sach)).setAdapter(adapter);
        findViewById(R.id.btn_them).setOnClickListener(v ->
                moForm.launch(DichVuFormActivity.taoIntentThem(this, danhMucId, tenDanhMuc)));

        taiDanhSach();
    }

    private void taiDanhSach() {
        GoiApi.napDanhSach(() -> !isFinishing(), api.layDichVu(danhMucId), stateView, adapter,
                "Danh mục này chưa có dịch vụ nào");
    }

    private void moDichVu(DichVu dv) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(dv.ten)
                .setItems(new String[]{"Sửa", "Xóa"}, (d, i) -> {
                    if (i == 0) {
                        moForm.launch(DichVuFormActivity.taoIntentSua(this, dv, getIntent().getStringExtra(EXTRA_TEN)));
                    } else {
                        XacNhanDialog.hoiXoa(this, "dịch vụ " + dv.ten, () ->
                                GoiApi.guiLenh(this, () -> !isFinishing(), api.xoaDichVu(dv.id),
                                        "Đã xóa " + dv.ten, this::taiDanhSach));
                    }
                })
                .show();
    }
}

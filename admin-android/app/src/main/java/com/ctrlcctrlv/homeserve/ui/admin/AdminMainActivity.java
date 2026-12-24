package com.ctrlcctrlv.homeserve.ui.admin;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.DieuHuong;
import com.ctrlcctrlv.homeserve.common.XacNhanDialog;
import com.ctrlcctrlv.homeserve.data.TokenStore;
import com.ctrlcctrlv.homeserve.ui.admin.baocao.BaoCaoFragment;
import com.ctrlcctrlv.homeserve.ui.admin.danhmuc.DanhMucFragment;
import com.ctrlcctrlv.homeserve.ui.admin.phanviec.BanPhanViecFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

// Màn hình chính của Quản trị: chỉ là cái vỏ chứa thanh tab.
// Bấm tab nào thì gắn Fragment của tab đó vào khung_noi_dung.
public class AdminMainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_main);

        // Đầu trang: tên người đăng nhập + nút Đăng xuất (hỏi lại trước khi thoát)
        ((TextView) findViewById(R.id.ten_dang_nhap)).setText(TokenStore.get(this).layHoTen());
        findViewById(R.id.nut_dang_xuat).setOnClickListener(v ->
                XacNhanDialog.hoi(this, "Đăng xuất?", null, "Đăng xuất", () -> DieuHuong.dangXuat(this)));

        BottomNavigationView thanhTab = findViewById(R.id.thanh_tab);
        thanhTab.setOnItemSelectedListener(item -> {
            ((TextView) findViewById(R.id.tieu_de_tab)).setText(item.getTitle());   // đầu trang = tên tab
            moTab(item.getItemId());
            return true;   // true = cho phép tab được chọn (tô đậm)
        });

        // Chỉ chọn tab mặc định khi mở lần đầu. Khi xoay màn hình,
        // Android tự giữ lại tab và Fragment đang mở, không cần làm lại.
        if (savedInstanceState == null) {
            thanhTab.setSelectedItemId(R.id.tab_phan_viec);
        }
    }

    // Dùng if/else chứ không dùng switch: từ AGP 8, R.id không còn là hằng số
    // nên switch (R.id...) báo lỗi biên dịch.
    private void moTab(int idTab) {
        Fragment f;
        if (idTab == R.id.tab_danh_muc) f = new DanhMucFragment();
        else if (idTab == R.id.tab_duyet) f = new DuyetFragment();
        else if (idTab == R.id.tab_bao_cao) f = new BaoCaoFragment();
        else f = new BanPhanViecFragment();
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.khung_noi_dung, f)
                .commit();
    }
}

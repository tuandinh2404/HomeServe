package com.ctrlcctrlv.homeserve.ui.tho;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.DieuHuong;
import com.ctrlcctrlv.homeserve.common.XacNhanDialog;
import com.ctrlcctrlv.homeserve.data.TokenStore;
import com.ctrlcctrlv.homeserve.ui.tho.hoso.HoSoFragment;
import com.ctrlcctrlv.homeserve.ui.tho.viec.ViecCuaToiFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

// Màn hình chính của Thợ: 2 tab Việc của tôi · Hồ sơ. Cách làm giống AdminMainActivity.
public class ThoMainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tho_main);

        // Đầu trang: tên người đăng nhập + nút Đăng xuất (hỏi lại trước khi thoát)
        ((TextView) findViewById(R.id.ten_dang_nhap)).setText(TokenStore.get(this).layHoTen());
        findViewById(R.id.nut_dang_xuat).setOnClickListener(v ->
                XacNhanDialog.hoi(this, "Đăng xuất?", null, "Đăng xuất", () -> DieuHuong.dangXuat(this)));

        BottomNavigationView thanhTab = findViewById(R.id.thanh_tab);
        thanhTab.setOnItemSelectedListener(item -> {
            ((TextView) findViewById(R.id.tieu_de_tab)).setText(item.getTitle());   // đầu trang = tên tab
            moTab(item.getItemId());
            return true;
        });

        if (savedInstanceState == null) {
            thanhTab.setSelectedItemId(R.id.tab_viec);
        }
    }

    private void moTab(int idTab) {
        Fragment f = (idTab == R.id.tab_ho_so) ? new HoSoFragment() : new ViecCuaToiFragment();
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.khung_noi_dung, f)
                .commit();
    }
}

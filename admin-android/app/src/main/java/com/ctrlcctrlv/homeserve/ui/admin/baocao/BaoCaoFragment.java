package com.ctrlcctrlv.homeserve.ui.admin.baocao;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.ctrlcctrlv.homeserve.R;
import com.google.android.material.tabs.TabLayout;

// Tab "Báo cáo" của Quản trị: 2 tab con Thống kê · Công nợ. Phụ trách: Tuấn.
// Làm giống tab "Duyệt" (DuyetFragment): thanh tab con ở trên, nội dung ở dưới.
public class BaoCaoFragment extends Fragment {

    public BaoCaoFragment() {
        super(R.layout.fragment_admin_baocao);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        TabLayout tabCon = view.findViewById(R.id.tab_bao_cao_con);
        tabCon.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { moTabCon(tab.getPosition()); }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });
        // Lần đầu mở: hiện tab con đang chọn (vị trí 0 = Thống kê).
        // Khi xoay màn hình, Android tự giữ Fragment con đang mở nên không gắn lại.
        if (savedInstanceState == null) {
            moTabCon(tabCon.getSelectedTabPosition());
        }
    }

    // Vị trí 0, 1 theo đúng thứ tự TabItem trong fragment_admin_baocao.xml
    private void moTabCon(int viTri) {
        Fragment f = (viTri == 1) ? new CongNoFragment() : new ThongKeFragment();
        getChildFragmentManager().beginTransaction()
                .replace(R.id.khung_bao_cao, f)
                .commit();
    }
}

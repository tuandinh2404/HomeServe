package com.ctrlcctrlv.homeserve.ui.admin.baocao;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.TienTe;
import com.ctrlcctrlv.homeserve.data.model.CongNo;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;

// Danh sách thợ + số hoa hồng còn nợ. Bấm 1 thợ → báo cho Fragment qua Listener.
public class CongNoAdapter extends RecyclerView.Adapter<CongNoAdapter.ViewHolder> {

    public interface Listener {
        void onBamTho(CongNo.Tho tho);
    }

    private final Listener listener;
    private List<CongNo.Tho> items = new ArrayList<>();

    public CongNoAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<CongNo.Tho> moi) {
        items = moi != null ? moi : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cong_no, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        CongNo.Tho t = items.get(position);
        h.tvTen.setText(t.hoTen);
        String sdt = t.sdt != null ? t.sdt + " · " : "";
        h.tvPhu.setText(sdt + t.soDonDaThanhToan + " đơn đã thanh toán");
        h.tvConNo.setText(TienTe.hien(t.conNo));
        // Còn nợ: chữ màu lỗi (đỏ theo theme) để quản trị thấy ngay; hết nợ: chữ thường
        h.tvConNo.setTextColor(MaterialColors.getColor(h.tvConNo, t.conNo > 0
                ? androidx.appcompat.R.attr.colorError
                : com.google.android.material.R.attr.colorOnSurfaceVariant));
        h.tvDaNop.setText("Đã nộp " + TienTe.hien(t.daNop));
        h.itemView.setOnClickListener(v -> listener.onBamTho(t));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTen, tvPhu, tvConNo, tvDaNop;

        ViewHolder(@NonNull View v) {
            super(v);
            tvTen = v.findViewById(R.id.tv_ten_tho);
            tvPhu = v.findViewById(R.id.tv_phu_tho);
            tvConNo = v.findViewById(R.id.tv_con_no);
            tvDaNop = v.findViewById(R.id.tv_da_nop);
        }
    }
}

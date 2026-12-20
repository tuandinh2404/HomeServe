package com.app.homeserve.ui.tho.viec;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.app.homeserve.R;
import com.app.homeserve.common.NgayVN;
import com.app.homeserve.data.model.ViecTho;

import java.util.ArrayList;
import java.util.List;

public class ViecThoAdapter extends RecyclerView.Adapter<ViecThoAdapter.ViecViewHolder> {

    public interface OnViecClickListener {
        void onViecClick(ViecTho viec);
    }

    private final List<ViecTho> danhSach = new ArrayList<>();
    private final OnViecClickListener listener;

    public ViecThoAdapter(OnViecClickListener listener) {
        this.listener = listener;
    }

    public void setData(List<ViecTho> items) {
        danhSach.clear();
        if (items != null) {
            danhSach.addAll(items);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViecViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_viec_tho, parent, false);
        return new ViecViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViecViewHolder holder, int position) {
        ViecTho item = danhSach.get(position);
        // /tho/toi/viec không trả tên dịch vụ, nên tiêu đề là mã đơn + mô tả của khách
        String tieuDe = "Đơn #" + item.yeuCauId;
        if (item.moTa != null && !item.moTa.isEmpty()) tieuDe += " · " + item.moTa;
        holder.tvTenDichVu.setText(tieuDe);
        holder.tvTrangThai.setText(item.trangThaiHienThi());
        holder.tvDiaChi.setText(item.diaChi != null ? item.diaChi : "");
        holder.tvThoiGian.setText("Khách muốn: " + NgayVN.hien(item.thoiGianMongMuon));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onViecClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return danhSach.size();
    }

    static class ViecViewHolder extends RecyclerView.ViewHolder {
        TextView tvTenDichVu, tvTrangThai, tvDiaChi, tvThoiGian;

        ViecViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTenDichVu = itemView.findViewById(R.id.tvTenDichVu);
            tvTrangThai = itemView.findViewById(R.id.tvTrangThai);
            tvDiaChi = itemView.findViewById(R.id.tvDiaChi);
            tvThoiGian = itemView.findViewById(R.id.tvThoiGian);
        }
    }
}
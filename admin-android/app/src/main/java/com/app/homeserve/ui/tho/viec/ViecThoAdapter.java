package com.app.homeserve.ui.tho.viec;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.app.homeserve.R;
import com.app.homeserve.data.model.YeuCau;

import java.util.ArrayList;
import java.util.List;

public class ViecThoAdapter extends RecyclerView.Adapter<ViecThoAdapter.ViecViewHolder> {

    public interface OnViecClickListener {
        void onViecClick(YeuCau yeuCau);
    }

    private final List<YeuCau> danhSach = new ArrayList<>();
    private final OnViecClickListener listener;

    public ViecThoAdapter(OnViecClickListener listener) {
        this.listener = listener;
    }

    public void setData(List<YeuCau> items) {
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
        YeuCau item = danhSach.get(position);
        holder.tvTenDichVu.setText(item.tenDichVu != null ? item.tenDichVu : "");
        holder.tvTrangThai.setText(item.trangThai != null ? item.trangThai : "");
        holder.tvDiaChi.setText(item.diaChi != null ? item.diaChi : "");
        holder.tvThoiGian.setText(item.thoiGianMongMuon != null ? item.thoiGianMongMuon : "");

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
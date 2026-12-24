package com.ctrlcctrlv.homeserve.ui.tho.viec;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.NgayVN;
import com.ctrlcctrlv.homeserve.common.Phieu;
import com.ctrlcctrlv.homeserve.data.model.ViecTho;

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
        // /tho/toi/viec không trả tên dịch vụ, nên tiêu đề là mô tả của khách
        holder.tvSoPhieu.setText(Phieu.so(item.yeuCauId));
        holder.tvTenDichVu.setText(item.moTa != null && !item.moTa.isEmpty() ? item.moTa : "Đơn " + Phieu.so(item.yeuCauId));
        Phieu.nhan(holder.tvTrangThai, item.trangThaiHienThi(), item.maTrangThai());
        Phieu.conDau(holder.tvConDau, item.trangThaiYeuCau);
        holder.tvDiaChi.setText(item.diaChi != null ? item.diaChi : "");
        holder.tvThoiGian.setText("Hẹn " + NgayVN.gio(item.thoiGianMongMuon));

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
        TextView tvSoPhieu, tvTenDichVu, tvTrangThai, tvDiaChi, tvThoiGian, tvConDau;

        ViecViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSoPhieu = itemView.findViewById(R.id.tvSoPhieu);
            tvTenDichVu = itemView.findViewById(R.id.tvTenDichVu);
            tvConDau = itemView.findViewById(R.id.tvConDau);
            tvTrangThai = itemView.findViewById(R.id.tvTrangThai);
            tvDiaChi = itemView.findViewById(R.id.tvDiaChi);
            tvThoiGian = itemView.findViewById(R.id.tvThoiGian);
        }
    }
}
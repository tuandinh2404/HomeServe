package com.ctrlcctrlv.homeserve.ui.admin.danhmuc;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.AnhDanhMuc;
import com.ctrlcctrlv.homeserve.data.model.DanhMuc;

import java.util.ArrayList;
import java.util.List;

public class DanhMucAdapter extends RecyclerView.Adapter<DanhMucAdapter.DanhMucViewHolder> {

    public interface Listener {
        void onSua(DanhMuc item);
        void onXoa(DanhMuc item);
        void onMo(DanhMuc item);   // bấm cả thẻ: xem dịch vụ + bảng giá của danh mục
    }

    private final Listener listener;
    private List<DanhMuc> items = new ArrayList<>();

    public DanhMucAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<DanhMuc> newItems) {
        this.items = newItems != null ? newItems : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DanhMucViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_danh_muc, parent, false);
        return new DanhMucViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DanhMucViewHolder holder, int position) {
        DanhMuc item = items.get(position);
        holder.tvTen.setText(item.getTen());
        holder.tvSoDichVu.setText(item.getSoDichVu() + " dịch vụ");
        AnhDanhMuc.hien(holder.ivAnh, null, item.getTen());   // danh mục chưa có ảnh riêng → ảnh có sẵn theo tên
        holder.btnSua.setOnClickListener(v -> listener.onSua(item));
        holder.btnXoa.setOnClickListener(v -> listener.onXoa(item));
        holder.itemView.setOnClickListener(v -> listener.onMo(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class DanhMucViewHolder extends RecyclerView.ViewHolder {
        TextView tvTen, tvSoDichVu;
        Button btnSua, btnXoa;
        ImageView ivAnh;

        DanhMucViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAnh = itemView.findViewById(R.id.ivAnh);
            tvTen = itemView.findViewById(R.id.tvTenDanhMuc);
            tvSoDichVu = itemView.findViewById(R.id.tvSoDichVu);
            btnSua = itemView.findViewById(R.id.btnSua);
            btnXoa = itemView.findViewById(R.id.btnXoa);
        }
    }
}
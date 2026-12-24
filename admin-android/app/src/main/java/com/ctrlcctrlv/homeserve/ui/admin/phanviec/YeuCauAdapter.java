package com.ctrlcctrlv.homeserve.ui.admin.phanviec;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.ctrlcctrlv.homeserve.R;
import com.ctrlcctrlv.homeserve.common.Phieu;
import com.ctrlcctrlv.homeserve.common.NgayVN;
import com.ctrlcctrlv.homeserve.data.model.YeuCau;
import java.util.List;

public class YeuCauAdapter extends RecyclerView.Adapter<YeuCauAdapter.YeuCauViewHolder> {

    private List<YeuCau> danhSachYeuCau;
    private OnItemClickListener listener;

    // Interface để xử lý sự kiện bấm vào từng dòng (phục vụ việc gán thợ sau này)
    public interface OnItemClickListener {
        void onItemClick(YeuCau yeuCau);
    }

    public YeuCauAdapter(List<YeuCau> danhSachYeuCau, OnItemClickListener listener) {
        this.danhSachYeuCau = danhSachYeuCau;
        this.listener = listener;
    }

    public void setDanhSach(List<YeuCau> danhSachMoi) {
        this.danhSachYeuCau = danhSachMoi;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public YeuCauViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_yeu_cau, parent, false);
        return new YeuCauViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull YeuCauViewHolder holder, int position) {
        YeuCau yeuCau = danhSachYeuCau.get(position);
        holder.tvSoPhieu.setText(Phieu.so(yeuCau.id));
        holder.tvTenDichVu.setText(yeuCau.tenDichVu);
        boolean coKhach = yeuCau.tenKhach != null && !yeuCau.tenKhach.isEmpty();
        holder.tvKhach.setVisibility(coKhach ? View.VISIBLE : View.GONE);
        holder.tvKhach.setText(coKhach ? "Khách: " + yeuCau.tenKhach : "");
        holder.tvDiaChi.setText(Phieu.diaChi(yeuCau.diaChi, yeuCau.tenKhuVuc));
        // Server gửi giờ UTC dạng ISO → "13:22 · T2, 21/12" giờ Việt Nam
        holder.tvThoiGian.setText("Hẹn " + NgayVN.gio(yeuCau.thoiGianMongMuon));
        // "CHO_NHAN" → nhãn "Chờ nhận" màu xám
        Phieu.nhan(holder.tvTrangThai, yeuCau.trangThai);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(yeuCau);
        });
    }

    @Override
    public int getItemCount() {
        return danhSachYeuCau != null ? danhSachYeuCau.size() : 0;
    }

    static class YeuCauViewHolder extends RecyclerView.ViewHolder {
        TextView tvSoPhieu, tvTenDichVu, tvKhach, tvDiaChi, tvThoiGian, tvTrangThai;

        public YeuCauViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSoPhieu = itemView.findViewById(R.id.tvSoPhieu);
            tvTenDichVu = itemView.findViewById(R.id.tvTenDichVu);
            tvKhach = itemView.findViewById(R.id.tvKhach);
            tvDiaChi = itemView.findViewById(R.id.tvDiaChi);
            tvThoiGian = itemView.findViewById(R.id.tvThoiGian);
            tvTrangThai = itemView.findViewById(R.id.tvTrangThai);
        }
    }
}
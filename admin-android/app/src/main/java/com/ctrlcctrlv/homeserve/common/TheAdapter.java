package com.ctrlcctrlv.homeserve.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ctrlcctrlv.homeserve.R;

import java.util.ArrayList;
import java.util.List;

// Danh sách thẻ dùng chung cho các màn chỉ cần hiện vài dòng chữ rồi bấm vào để xử lý:
// hồ sơ thợ, báo giá vượt trần, khiếu nại, dịch vụ. Mỗi màn chỉ cần nói thẻ hiện chữ gì.
//
//   adapter = new TheAdapter<>(hs -> new TheAdapter.Dong(hs.hoTen, "Chờ duyệt", "Điện · Quận 1", null),
//                              hs -> moHoSo(hs));
//
// Dòng nào null / rỗng thì ẩn. nhanDo = true: chữ nhãn màu đỏ (vd "Vượt trần").
public class TheAdapter<T> extends RecyclerView.Adapter<TheAdapter.The> {

    public static final class Dong {
        final String tieuDe, nhan, dong2, dong3;
        final boolean nhanDo;

        public Dong(String tieuDe, String nhan, String dong2, String dong3) {
            this(tieuDe, nhan, dong2, dong3, false);
        }

        public Dong(String tieuDe, String nhan, String dong2, String dong3, boolean nhanDo) {
            this.tieuDe = tieuDe;
            this.nhan = nhan;
            this.dong2 = dong2;
            this.dong3 = dong3;
            this.nhanDo = nhanDo;
        }
    }

    public interface CachHien<T> { Dong hien(T item); }
    public interface KhiBam<T> { void bam(T item); }
    public interface HienAnh<T> { void hien(ImageView iv, T item); }

    private final List<T> danhSach = new ArrayList<>();
    private final CachHien<T> cachHien;
    private final KhiBam<T> khiBam;
    private HienAnh<T> hienAnh;   // null = thẻ không có ảnh (mặc định)

    public TheAdapter(CachHien<T> cachHien, KhiBam<T> khiBam) {
        this.cachHien = cachHien;
        this.khiBam = khiBam;
    }

    // Bật ảnh nhỏ bên trái thẻ, vd: adapter.datAnh((iv, dv) -> AnhDanhMuc.hien(iv, dv.anhUrl, tenDanhMuc));
    public void datAnh(HienAnh<T> hienAnh) {
        this.hienAnh = hienAnh;
    }

    public void setData(List<T> moi) {
        danhSach.clear();
        if (moi != null) danhSach.addAll(moi);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public The onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new The(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_the, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull The h, int position) {
        T item = danhSach.get(position);
        Dong d = cachHien.hien(item);
        dat(h.tvTieuDe, d.tieuDe);
        dat(h.tvNhan, d.nhan);
        dat(h.tvDong2, d.dong2);
        dat(h.tvDong3, d.dong3);
        h.tvNhan.setTextColor(d.nhanDo ? h.mauDo : h.mauThuong);
        h.ivAnh.setVisibility(hienAnh != null ? View.VISIBLE : View.GONE);
        if (hienAnh != null) hienAnh.hien(h.ivAnh, item);
        h.itemView.setOnClickListener(v -> khiBam.bam(item));
    }

    private static void dat(TextView tv, String chu) {
        boolean co = chu != null && !chu.isEmpty();
        tv.setVisibility(co ? View.VISIBLE : View.GONE);
        tv.setText(co ? chu : "");
    }

    @Override
    public int getItemCount() {
        return danhSach.size();
    }

    static class The extends RecyclerView.ViewHolder {
        final TextView tvTieuDe, tvNhan, tvDong2, tvDong3;
        final ImageView ivAnh;
        final int mauDo, mauThuong;

        The(@NonNull View v) {
            super(v);
            ivAnh = v.findViewById(R.id.iv_anh);
            tvTieuDe = v.findViewById(R.id.tv_tieu_de);
            tvNhan = v.findViewById(R.id.tv_nhan);
            tvDong2 = v.findViewById(R.id.tv_dong_2);
            tvDong3 = v.findViewById(R.id.tv_dong_3);
            mauThuong = tvNhan.getCurrentTextColor();
            mauDo = com.google.android.material.color.MaterialColors.getColor(v, androidx.appcompat.R.attr.colorError);
        }
    }
}

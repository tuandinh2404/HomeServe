package com.ctrlcctrlv.homeserve.common;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.activity.result.ActivityResultCaller;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import com.ctrlcctrlv.homeserve.data.api.ApiClient;
import com.ctrlcctrlv.homeserve.data.api.TaiLenApi;
import com.bumptech.glide.Glide;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.function.Supplier;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Response;

// Chọn 1 ảnh trong máy → thu nhỏ + nén JPEG → POST /tai-len → trả link https.
// Dùng cho ảnh bằng cấp, giấy tờ tùy thân (thợ) và ảnh dịch vụ (quản trị).
//
// Phải tạo lúc khai báo biến (trước onCreate), vì Android bắt đăng ký trình chọn ảnh sớm:
//   private final TaiAnh taiAnh = new TaiAnh(this, this::requireContext);       // trong Fragment
//   taiAnh.chon(this::isAdded, () -> hienDangTai(), url -> ..., loi -> ...);    // khi bấm "Chọn ảnh"
// Trình chọn ảnh của hệ thống không cần xin quyền đọc bộ nhớ.
public final class TaiAnh {

    public interface KhiXong { void xong(String url); }
    public interface KhiLoi { void loi(String thongBao); }

    // Server nhận tối đa 5 MiB. Ảnh 1600 px, JPEG 85 thường chỉ 200–500 KB mà vẫn đọc rõ chữ trên bằng cấp.
    private static final int CANH_TOI_DA = 1600;
    private static final int CHAT_LUONG = 85;

    private final Supplier<Context> layContext;
    private final ActivityResultLauncher<PickVisualMediaRequest> trinhChon;
    private final Handler luongChinh = new Handler(Looper.getMainLooper());
    private GoiApi.ConMo conMo;
    private Runnable batDau;
    private KhiXong khiXong;
    private KhiLoi khiLoi;

    public TaiAnh(ActivityResultCaller caller, Supplier<Context> layContext) {
        this.layContext = layContext;
        trinhChon = caller.registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri != null) tai(uri);   // null = người dùng bấm quay lại, không chọn gì
        });
    }

    public void chon(GoiApi.ConMo conMo, Runnable batDau, KhiXong khiXong, KhiLoi khiLoi) {
        this.conMo = conMo;
        this.batDau = batDau;
        this.khiXong = khiXong;
        this.khiLoi = khiLoi;
        trinhChon.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void tai(Uri uri) {
        Context app = layContext.get().getApplicationContext();
        batDau.run();
        // Đọc ảnh + gọi mạng phải chạy ngoài luồng giao diện
        new Thread(() -> {
            String url = null, loi;
            try {
                // Glide tự xoay ảnh theo EXIF và thu nhỏ khi đọc, không nạp nguyên ảnh 12 MP vào RAM
                Bitmap anh = Glide.with(app).asBitmap().load(uri).fitCenter().submit(CANH_TOI_DA, CANH_TOI_DA).get();
                ByteArrayOutputStream ra = new ByteArrayOutputStream();
                anh.compress(Bitmap.CompressFormat.JPEG, CHAT_LUONG, ra);
                RequestBody than = RequestBody.create(ra.toByteArray(), MediaType.get("image/jpeg"));
                Response<TaiLenApi.KetQua> res = ApiClient.get(app).create(TaiLenApi.class).taiLen(than).execute();
                if (res.isSuccessful() && res.body() != null && res.body().url != null) {
                    url = res.body().url;
                    loi = null;
                } else {
                    loi = LoiApiHelper.thongBao(res);
                }
            } catch (IOException e) {
                loi = LoiApiHelper.LOI_MANG;
            } catch (Exception e) {
                loi = "Không đọc được ảnh này, chọn ảnh khác";
            }
            final String ketQua = url, thongBao = loi;
            luongChinh.post(() -> {
                if (!conMo.conMo()) return;
                if (ketQua != null) khiXong.xong(ketQua);
                else khiLoi.loi(thongBao);
            });
        }).start();
    }
}

package com.ctrlcctrlv.homeserve.data.api;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.TypeAdapter;
import com.google.gson.reflect.TypeToken;

import java.lang.annotation.Annotation;
import java.lang.reflect.Type;

import okhttp3.ResponseBody;
import retrofit2.Converter;
import retrofit2.Retrofit;

// Server bọc mọi kết quả THÀNH CÔNG thành:  { "status": 200, "data": <dữ liệu> }
// Lớp này bóc lấy phần "data" rồi mới cho Gson đổi sang object Java.
// Nhờ vậy interface API vẫn viết gọn như bình thường:
//   Call<KetQuaDangNhap> dangNhap(...);      Call<List<DanhMuc>> layDanhMuc();
// chứ không phải bọc thêm một lớp ở mọi chỗ.
//
// Muốn biết mã trạng thái thì vẫn dùng response.code() / response.isSuccessful() như cũ,
// giá trị đó luôn bằng "status" trong JSON.
// Lỗi (4xx, 5xx) KHÔNG đi qua đây: Retrofit để nguyên trong errorBody,
// LoiApiHelper đọc "loi", "truong" như trước.
public class BocDataConverterFactory extends Converter.Factory {

    private final Gson gson = new Gson();

    @Override
    public Converter<ResponseBody, ?> responseBodyConverter(Type type, Annotation[] annotations,
                                                            Retrofit retrofit) {
        TypeAdapter<?> adapter = gson.getAdapter(TypeToken.get(type));
        return body -> {
            try (ResponseBody b = body) {
                JsonElement goc = JsonParser.parseString(b.string());
                return adapter.fromJsonTree(bocData(goc));
            }
        };
    }

    // Có dạng { "status": ..., "data": ... } thì lấy "data".
    // Không có (server bản cũ chưa bọc) thì dùng nguyên, để app không hỏng trong lúc chuyển.
    private static JsonElement bocData(JsonElement goc) {
        if (goc.isJsonObject()) {
            JsonObject obj = goc.getAsJsonObject();
            if (obj.has("status") && obj.has("data")) return obj.get("data");
        }
        return goc;
    }
}

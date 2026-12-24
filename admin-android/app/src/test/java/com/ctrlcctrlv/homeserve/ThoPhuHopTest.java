package com.ctrlcctrlv.homeserve;

import static org.junit.Assert.assertEquals;

import com.ctrlcctrlv.homeserve.data.model.ThoPhuHop;
import com.google.gson.Gson;

import org.junit.Test;

// JSON thật của GET /yeu-cau/{id}/tho-phu-hop: diem_tb là chuỗi vì cột NUMERIC.
public class ThoPhuHopTest {

    @Test
    public void docDiemTbDangChuoi() {
        String json = "{\"tho_id\":3,\"ho_ten\":\"Trần Văn Điện\",\"diem_tb\":\"4.0\",\"so_viec\":12}";
        ThoPhuHop t = new Gson().fromJson(json, ThoPhuHop.class);
        assertEquals(3, t.id);
        assertEquals("Trần Văn Điện (4.0 sao)", t.toString());
    }
}

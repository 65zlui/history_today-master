package com.animee.todayhistory.backend.service;

import com.animee.todayhistory.backend.model.ApiModels.LaoHuangliHoursResponse;
import com.animee.todayhistory.backend.model.ApiModels.LaoHuangliResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AlmanacServiceTest {

    private final AlmanacService service = new AlmanacService();

    @Test
    void getDailyAlmanac_returnsValidFields() {
        LaoHuangliResponse resp = service.getDailyAlmanac("2026-12-29");
        assertEquals(0, resp.error_code());
        assertNotNull(resp.result());
        assertEquals("2026-12-29", resp.result().yangli());
        assertFalse(resp.result().yinli().isBlank());
        assertFalse(resp.result().wuxing().isBlank());
        assertFalse(resp.result().chongsha().isBlank());
        assertFalse(resp.result().baiji().isBlank());
        assertFalse(resp.result().yi().isBlank());
        assertFalse(resp.result().ji().isBlank());
    }

    @Test
    void getHourlyAlmanac_returnsTwelveShichen() {
        LaoHuangliHoursResponse resp = service.getHourlyAlmanac("2026-12-29");
        assertEquals(0, resp.error_code());
        assertEquals(12, resp.result().size());
        assertEquals("23:00 - 00:59", resp.result().get(0).hours());
        assertEquals("11:00 - 12:59", resp.result().get(6).hours());
        assertEquals("21:00 - 22:59", resp.result().get(11).hours());
        assertTrue(resp.result().stream().allMatch(i -> !i.des().isBlank() && !i.yi().isBlank()));
    }

    @Test
    void getDailyAlmanac_rejectsInvalidDate() {
        LaoHuangliResponse resp = service.getDailyAlmanac("bad-date");
        assertNotEquals(0, resp.error_code());
        assertNull(resp.result());
    }
}

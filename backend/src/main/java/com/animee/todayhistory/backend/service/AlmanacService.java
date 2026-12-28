package com.animee.todayhistory.backend.service;

import com.animee.todayhistory.backend.model.ApiModels.LaoHuangliHourItem;
import com.animee.todayhistory.backend.model.ApiModels.LaoHuangliHoursResponse;
import com.animee.todayhistory.backend.model.ApiModels.LaoHuangliResponse;
import com.animee.todayhistory.backend.model.ApiModels.LaoHuangliResult;
import com.nlf.calendar.Lunar;
import com.nlf.calendar.LunarTime;
import com.nlf.calendar.Solar;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于 cn.6tail:lunar 的纯本地老黄历与十二时辰计算服务（零外部 API 依赖、毫秒级响应）。
 */
@Service
public class AlmanacService {

    private static final String[] SHICHEN_RANGES = {
            "23:00 - 00:59",
            "01:00 - 02:59",
            "03:00 - 04:59",
            "05:00 - 06:59",
            "07:00 - 08:59",
            "09:00 - 10:59",
            "11:00 - 12:59",
            "13:00 - 14:59",
            "15:00 - 16:59",
            "17:00 - 18:59",
            "19:00 - 20:59",
            "21:00 - 22:59"
    };

    public LaoHuangliResponse getDailyAlmanac(String dateStr) {
        LocalDate date = parseFlexibleDate(dateStr);
        if (date == null) {
            return LaoHuangliResponse.error(10001, "无效的日期格式，请使用 yyyy-MM-dd");
        }

        Solar solar = Solar.fromYmd(date.getYear(), date.getMonthValue(), date.getDayOfMonth());
        Lunar lunar = solar.getLunar();

        String yangli = String.format("%04d-%02d-%02d", date.getYear(), date.getMonthValue(), date.getDayOfMonth());
        String yinli = String.format("%s(%s)年%s月%s",
                lunar.getYearInGanZhi(),
                lunar.getYearShengXiao(),
                lunar.getMonthInChinese(),
                lunar.getDayInChinese());
        String wuxing = lunar.getDayNaYin();
        String chongsha = "冲" + lunar.getDayChongDesc() + "煞" + lunar.getDaySha();
        String baiji = lunar.getPengZuGan() + " " + lunar.getPengZuZhi();
        String jishen = joinOrDefault(lunar.getDayJiShen(), "无");
        String xiongshen = joinOrDefault(lunar.getDayXiongSha(), "无");
        String yi = joinOrDefault(lunar.getDayYi(), "诸事不宜");
        String ji = joinOrDefault(lunar.getDayJi(), "诸事不宜");

        LaoHuangliResult result = new LaoHuangliResult(
                yangli,
                yangli,
                yinli,
                wuxing,
                chongsha,
                baiji,
                jishen,
                yi,
                xiongshen,
                ji
        );
        return LaoHuangliResponse.ok(result);
    }

    public LaoHuangliHoursResponse getHourlyAlmanac(String dateStr) {
        LocalDate date = parseFlexibleDate(dateStr);
        if (date == null) {
            return LaoHuangliHoursResponse.error(10001, "无效的日期格式，请使用 yyyy-MM-dd");
        }

        Solar solar = Solar.fromYmd(date.getYear(), date.getMonthValue(), date.getDayOfMonth());
        Lunar lunar = solar.getLunar();
        String yangli = String.format("%04d-%02d-%02d", date.getYear(), date.getMonthValue(), date.getDayOfMonth());

        List<LunarTime> rawTimes = lunar.getTimes();
        List<LaoHuangliHourItem> items = new ArrayList<>(12);
        // lunar.getTimes() 返回 13 项（早子 00:00..、丑、...、亥、晚子 23:00..），取前 12 项并统一标准时段
        int limit = Math.min(12, rawTimes.size());
        for (int i = 0; i < limit; i++) {
            LunarTime t = rawTimes.get(i);
            String des = String.format("冲%s 煞%s 喜神%s 财神%s 福神%s",
                    t.getChongDesc(),
                    t.getSha(),
                    t.getPositionXiDesc(),
                    t.getPositionCaiDesc(),
                    t.getPositionFuDesc());
            items.add(new LaoHuangliHourItem(
                    yangli,
                    SHICHEN_RANGES[i],
                    des,
                    joinOrDefault(t.getYi(), "无"),
                    joinOrDefault(t.getJi(), "无")
            ));
        }
        return LaoHuangliHoursResponse.ok(items);
    }

    static LocalDate parseFlexibleDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) {
            return null;
        }
        String[] parts = dateStr.trim().split("-");
        if (parts.length != 3) {
            return null;
        }
        try {
            int y = Integer.parseInt(parts[0]);
            int m = Integer.parseInt(parts[1]);
            int d = Integer.parseInt(parts[2]);
            if (y < 1900 || y > 2100) {
                return null;
            }
            return LocalDate.of(y, m, d);
        } catch (Exception e) {
            return null;
        }
    }

    private static String joinOrDefault(List<String> list, String fallback) {
        if (list == null || list.isEmpty()) {
            return fallback;
        }
        return String.join(" ", list);
    }
}

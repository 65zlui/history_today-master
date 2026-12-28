package com.animee.todayhistory.backend.model;

import java.util.List;

/**
 * 与 Android 客户端 4 个 Bean 字段完全一致的响应模型。
 */
public final class ApiModels {

    private ApiModels() {}

    public record LaoHuangliResponse(
            String reason,
            LaoHuangliResult result,
            int error_code
    ) {
        public static LaoHuangliResponse ok(LaoHuangliResult result) {
            return new LaoHuangliResponse("success", result, 0);
        }

        public static LaoHuangliResponse error(int code, String reason) {
            return new LaoHuangliResponse(reason, null, code);
        }
    }

    public record LaoHuangliResult(
            String id,
            String yangli,
            String yinli,
            String wuxing,
            String chongsha,
            String baiji,
            String jishen,
            String yi,
            String xiongshen,
            String ji
    ) {}

    public record LaoHuangliHoursResponse(
            String reason,
            int error_code,
            List<LaoHuangliHourItem> result
    ) {
        public static LaoHuangliHoursResponse ok(List<LaoHuangliHourItem> result) {
            return new LaoHuangliHoursResponse("success", 0, result);
        }

        public static LaoHuangliHoursResponse error(int code, String reason) {
            return new LaoHuangliHoursResponse(reason, code, List.of());
        }
    }

    public record LaoHuangliHourItem(
            String yangli,
            String hours,
            String des,
            String yi,
            String ji
    ) {}

    public record HistoryResponse(
            String reason,
            int error_code,
            List<HistoryEventItem> result
    ) {
        public static HistoryResponse ok(List<HistoryEventItem> result) {
            return new HistoryResponse("success", 0, result);
        }

        public static HistoryResponse error(int code, String reason) {
            return new HistoryResponse(reason, code, List.of());
        }
    }

    public record HistoryEventItem(
            String day,
            String date,
            String title,
            String e_id
    ) {}

    public record HistoryDescResponse(
            String reason,
            int error_code,
            List<HistoryDescItem> result
    ) {
        public static HistoryDescResponse ok(List<HistoryDescItem> result) {
            return new HistoryDescResponse("success", 0, result);
        }

        public static HistoryDescResponse error(int code, String reason) {
            return new HistoryDescResponse(reason, code, List.of());
        }
    }

    public record HistoryDescItem(
            String e_id,
            String title,
            String content,
            String picNo,
            List<PicUrlItem> picUrl
    ) {}

    public record PicUrlItem(
            String pic_title,
            int id,
            String url
    ) {}
}

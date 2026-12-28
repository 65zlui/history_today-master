package com.animee.todayhistory.backend.controller;

import com.animee.todayhistory.backend.model.ApiModels.HistoryDescResponse;
import com.animee.todayhistory.backend.model.ApiModels.HistoryResponse;
import com.animee.todayhistory.backend.model.ApiModels.LaoHuangliHoursResponse;
import com.animee.todayhistory.backend.model.ApiModels.LaoHuangliResponse;
import com.animee.todayhistory.backend.service.AlmanacService;
import com.animee.todayhistory.backend.service.HistoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 兼容原有聚合数据路径与响应结构的自研接口控制器。
 */
@RestController
public class ApiController {

    private final AlmanacService almanacService;
    private final HistoryService historyService;

    public ApiController(AlmanacService almanacService, HistoryService historyService) {
        this.almanacService = almanacService;
        this.historyService = historyService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "ok", "service", "todayhistory-backend");
    }

    @GetMapping("/laohuangli/d")
    public LaoHuangliResponse getDailyAlmanac(
            @RequestParam("date") String date,
            @RequestParam(value = "key", required = false) String key
    ) {
        return almanacService.getDailyAlmanac(date);
    }

    @GetMapping("/laohuangli/h")
    public LaoHuangliHoursResponse getHourlyAlmanac(
            @RequestParam("date") String date,
            @RequestParam(value = "key", required = false) String key
    ) {
        return almanacService.getHourlyAlmanac(date);
    }

    @GetMapping("/todayOnhistory/queryEvent")
    public HistoryResponse queryEvent(
            @RequestParam("date") String date,
            @RequestParam(value = "key", required = false) String key
    ) {
        return historyService.getEventsByDate(date);
    }

    @GetMapping("/todayOnhistory/queryDetail")
    public HistoryDescResponse queryDetail(
            @RequestParam("e_id") String eventId,
            @RequestParam(value = "key", required = false) String key
    ) {
        return historyService.getEventDetail(eventId);
    }
}

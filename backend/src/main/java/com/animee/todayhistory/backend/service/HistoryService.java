package com.animee.todayhistory.backend.service;

import com.animee.todayhistory.backend.model.ApiModels.HistoryDescItem;
import com.animee.todayhistory.backend.model.ApiModels.HistoryDescResponse;
import com.animee.todayhistory.backend.model.ApiModels.HistoryEventItem;
import com.animee.todayhistory.backend.model.ApiModels.HistoryResponse;
import com.animee.todayhistory.backend.model.ApiModels.PicUrlItem;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 历史上的今天数据服务：
 * - 国内直连优先：百度百科历史上的今天静态 JSON
 * - 兜底源：中文维基百科 REST API
 * - 缓存：Caffeine 内存 LRU + /tmp 本地文件缓存
 */
@Service
public class HistoryService {

    private static final Logger log = LoggerFactory.getLogger(HistoryService.class);
    private static final String USER_AGENT = "TodayHistoryBackend/1.0 (+https://github.com/65zlui/history_today-master)";
    private static final Path DISK_CACHE_DIR = Path.of("/tmp/todayhistory-cache");

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private final Cache<String, List<CachedEvent>> dayEventsCache = Caffeine.newBuilder()
            .maximumSize(400)
            .expireAfterWrite(12, TimeUnit.HOURS)
            .build();

    private final Cache<String, CachedEvent> eventByIdCache = Caffeine.newBuilder()
            .maximumSize(5000)
            .expireAfterWrite(24, TimeUnit.HOURS)
            .build();

    private final Cache<String, HistoryDescItem> detailCache = Caffeine.newBuilder()
            .maximumSize(2000)
            .expireAfterWrite(24, TimeUnit.HOURS)
            .build();

    public record CachedEvent(
            String id,
            String day,
            String date,
            String title,
            String desc,
            String link,
            String picUrl
    ) {}

    public HistoryService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(4))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public HistoryResponse getEventsByDate(String dateStr) {
        int[] md = parseMonthDay(dateStr);
        if (md == null) {
            return HistoryResponse.error(10001, "无效的日期格式，请使用 M/d");
        }
        int month = md[0];
        int day = md[1];
        List<CachedEvent> events = loadDayEvents(month, day);
        if (events.isEmpty()) {
            return HistoryResponse.error(20001, "暂未获取到该日期的历史事件");
        }
        List<HistoryEventItem> responseItems = events.stream()
                .map(e -> new HistoryEventItem(e.day(), e.date(), e.title(), e.id()))
                .toList();
        return HistoryResponse.ok(responseItems);
    }

    public HistoryDescResponse getEventDetail(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            return HistoryDescResponse.error(10001, "缺少事件 ID");
        }
        String cleanId = eventId.trim();
        HistoryDescItem cachedDetail = detailCache.getIfPresent(cleanId);
        if (cachedDetail != null) {
            return HistoryDescResponse.ok(List.of(cachedDetail));
        }

        CachedEvent event = eventByIdCache.getIfPresent(cleanId);
        if (event == null) {
            // 实例冷启动场景：从 e_id（如 bb_1225_0 / wk_1225_0）反解月日并回填缓存
            String[] parts = cleanId.split("_");
            if (parts.length == 3 && parts[1].length() == 4) {
                try {
                    int m = Integer.parseInt(parts[1].substring(0, 2));
                    int d = Integer.parseInt(parts[1].substring(2, 4));
                    loadDayEvents(m, d);
                    event = eventByIdCache.getIfPresent(cleanId);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (event == null) {
            return HistoryDescResponse.error(20002, "未找到该历史事件详情");
        }

        String content = event.desc() != null && !event.desc().isBlank() ? event.desc() : event.title();
        List<PicUrlItem> pics = new ArrayList<>();
        if (event.picUrl() != null && !event.picUrl().isBlank()) {
            pics.add(new PicUrlItem(event.title(), 1, event.picUrl()));
        }

        // 若条目带外链，尝试 4 秒内拉取更丰富的摘要与配图，失败自动降级
        if (content.length() < 120 && event.link() != null && event.link().startsWith("http")) {
            String fetchedSummary = fetchPageSummary(event.link());
            if (fetchedSummary != null && fetchedSummary.length() > content.length()) {
                content = fetchedSummary;
            }
        }

        HistoryDescItem item = new HistoryDescItem(
                event.id(),
                event.title(),
                content,
                String.valueOf(pics.size()),
                pics
        );
        detailCache.put(cleanId, item);
        return HistoryDescResponse.ok(List.of(item));
    }

    private List<CachedEvent> loadDayEvents(int month, int day) {
        String key = String.format("%02d%02d", month, day);
        List<CachedEvent> mem = dayEventsCache.getIfPresent(key);
        if (mem != null && !mem.isEmpty()) {
            return mem;
        }

        List<CachedEvent> disk = readDiskCache(key);
        if (disk != null && !disk.isEmpty()) {
            indexEvents(key, disk);
            return disk;
        }

        // 1. 主源：百度百科历史上的今天静态 JSON（国内直连稳定）
        List<CachedEvent> events = fetchFromBaiduBaike(month, day);
        // 2. 兜底源：中文维基百科 REST API
        if (events.isEmpty()) {
            events = fetchFromWikipedia(month, day);
        }

        if (!events.isEmpty()) {
            indexEvents(key, events);
            writeDiskCache(key, events);
        }
        return events;
    }

    private void indexEvents(String dayKey, List<CachedEvent> events) {
        dayEventsCache.put(dayKey, events);
        for (CachedEvent e : events) {
            eventByIdCache.put(e.id(), e);
        }
    }

    private List<CachedEvent> fetchFromBaiduBaike(int month, int day) {
        String mm = String.format("%02d", month);
        String mmdd = String.format("%02d%02d", month, day);
        String url = "https://baike.baidu.com/cms/home/eventsOnHistory/" + mm + ".json";
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .header("User-Agent", USER_AGENT)
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() != 200 || resp.body().isBlank()) {
                return List.of();
            }

            JsonNode root = objectMapper.readTree(resp.body());
            JsonNode list = root.path(mm).path(mmdd);
            if (!list.isArray()) {
                return List.of();
            }

            List<CachedEvent> result = new ArrayList<>();
            int idx = 0;
            for (JsonNode node : list) {
                String year = node.path("year").asText("").trim();
                String title = cleanHtml(node.path("title").asText(""));
                if (title.isEmpty()) continue;
                String desc = cleanHtml(node.path("desc").asText(""));
                String link = node.path("link").asText("").trim();
                String picUrl = node.path("pic_calendar").asText("").trim();
                if (picUrl.isEmpty()) {
                    picUrl = node.path("pic_share").asText("").trim();
                }

                String dateLabel = formatChineseDate(year, month, day);
                String id = String.format("bb_%s_%d", mmdd, idx++);
                result.add(new CachedEvent(id, month + "/" + day, dateLabel, title, desc, link, picUrl));
            }
            return result;
        } catch (Exception e) {
            log.warn("Baidu Baike fetch failed for {}/{}: {}", month, day, e.getMessage());
            return List.of();
        }
    }

    private List<CachedEvent> fetchFromWikipedia(int month, int day) {
        String mm = String.format("%02d", month);
        String dd = String.format("%02d", day);
        String mmdd = mm + dd;
        String url = "https://zh.wikipedia.org/api/rest_v1/feed/onthisday/events/" + mm + "/" + dd;
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .header("User-Agent", USER_AGENT)
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() != 200 || resp.body().isBlank()) {
                return List.of();
            }

            JsonNode root = objectMapper.readTree(resp.body());
            JsonNode events = root.path("events");
            if (!events.isArray()) {
                return List.of();
            }

            List<CachedEvent> result = new ArrayList<>();
            int idx = 0;
            for (JsonNode node : events) {
                String year = node.path("year").asText("").trim();
                String title = cleanHtml(node.path("text").asText(""));
                if (title.isEmpty()) continue;

                String desc = title;
                String picUrl = "";
                String link = "";
                JsonNode firstPage = node.path("pages").path(0);
                if (!firstPage.isMissingNode()) {
                    String extract = firstPage.path("extract").asText("").trim();
                    if (!extract.isEmpty()) desc = extract;
                    picUrl = firstPage.path("thumbnail").path("source").asText("").trim();
                    link = firstPage.path("content_urls").path("desktop").path("page").asText("").trim();
                }

                String dateLabel = formatChineseDate(year, month, day);
                String id = String.format("wk_%s_%d", mmdd, idx++);
                result.add(new CachedEvent(id, month + "/" + day, dateLabel, title, desc, link, picUrl));
            }
            return result;
        } catch (Exception e) {
            log.warn("Wikipedia fetch failed for {}/{}: {}", month, day, e.getMessage());
            return List.of();
        }
    }

    private String fetchPageSummary(String url) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .header("User-Agent", USER_AGENT)
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() != 200 || resp.body().isBlank()) {
                return null;
            }
            var doc = Jsoup.parse(resp.body());
            String meta = doc.select("meta[name=description]").attr("content").trim();
            return meta.isBlank() ? null : meta;
        } catch (Exception e) {
            return null;
        }
    }

    private List<CachedEvent> readDiskCache(String dayKey) {
        try {
            Path file = DISK_CACHE_DIR.resolve(dayKey + ".json");
            if (!Files.exists(file)) return null;
            String json = Files.readString(file, StandardCharsets.UTF_8);
            CachedEvent[] arr = objectMapper.readValue(json, CachedEvent[].class);
            return arr == null ? null : List.of(arr);
        } catch (Exception e) {
            return null;
        }
    }

    private void writeDiskCache(String dayKey, List<CachedEvent> events) {
        try {
            Files.createDirectories(DISK_CACHE_DIR);
            Path file = DISK_CACHE_DIR.resolve(dayKey + ".json");
            Files.writeString(file, objectMapper.writeValueAsString(events), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    static int[] parseMonthDay(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) return null;
        String[] parts = dateStr.trim().split("/");
        if (parts.length != 2) return null;
        try {
            int m = Integer.parseInt(parts[0]);
            int d = Integer.parseInt(parts[1]);
            if (m < 1 || m > 12 || d < 1 || d > 31) return null;
            return new int[]{m, d};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String formatChineseDate(String year, int month, int day) {
        if (year.isEmpty()) {
            return month + "月" + day + "日";
        }
        if (year.startsWith("-")) {
            return "前" + year.substring(1) + "年" + month + "月" + day + "日";
        }
        return year + "年" + month + "月" + day + "日";
    }

    private static String cleanHtml(String raw) {
        if (raw == null || raw.isBlank()) return "";
        return Jsoup.parse(raw).text().trim();
    }
}

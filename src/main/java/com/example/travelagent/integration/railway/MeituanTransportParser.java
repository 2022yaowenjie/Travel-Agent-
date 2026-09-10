package com.example.travelagent.integration.railway;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class MeituanTransportParser {

    private static final Pattern TRAIN_NUMBER = Pattern.compile(
            "(?i)(?<![A-Z0-9])([GDCZTKSLY]\\d{1,5})(?![A-Z0-9])");
    private static final Pattern TIME = Pattern.compile("(?<!\\d)([01]\\d|2[0-3]):[0-5]\\d(?!\\d)");
    private static final Pattern PRICE = Pattern.compile(
            "(?:[￥¥]\\s*[\\dXx]+(?:\\.\\d{1,2})?|(?:人民币|CNY)\\s*[\\dXx]+(?:\\.\\d{1,2})?|[\\dXx]+(?:\\.\\d{1,2})?\\s*元)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern DURATION = Pattern.compile(
            "(?:总耗时|耗时|历时|运行时间)[：:]?\\s*([0-9小时分钟]+)|(\\d+小时(?:\\d+分钟)?|\\d+分钟)");
    private static final Pattern DEPARTURE_STATION = Pattern.compile(
            "(?:出发站|始发站|起点)[：:]?\\s*([\\p{IsHan}]{2,12}站)");
    private static final Pattern ARRIVAL_STATION = Pattern.compile(
            "(?:到达站|终点站|终到站)[：:]?\\s*([\\p{IsHan}]{2,12}站)");
    private static final Pattern STATION = Pattern.compile("([\\p{IsHan}]{2,12}站)");
    private static final Pattern AVAILABILITY = Pattern.compile(
            "(?:余票|票量|库存)[：:]?\\s*([^|，,。；;\\n]{1,20})");
    private static final Pattern AVAILABILITY_WORD = Pattern.compile("有票|充足|无票|售罄|候补|可预订|可订");
    private static final Pattern URL = Pattern.compile("https?://[^\\s)>|]+", Pattern.CASE_INSENSITIVE);

    public List<TransportOption> parse(String content, String direction,
                                       String origin, String destination,
                                       String seatType, int travelers) {
        if (content == null || content.isBlank()) return List.of();

        Map<String, TransportOption> options = new LinkedHashMap<>();
        parseLineContexts(content, direction, origin, destination, seatType, travelers, options);
        // 结构化表格比周围的概述文字更可靠，最后解析可在字段完整度相同时覆盖文本结果。
        parseTables(content, direction, origin, destination, seatType, travelers, options);
        return List.copyOf(options.values());
    }

    public boolean containsTrainNumber(String content) {
        return content != null && TRAIN_NUMBER.matcher(content).find();
    }

    private void parseLineContexts(String content, String direction,
                                   String origin, String destination,
                                   String seatType, int travelers,
                                   Map<String, TransportOption> options) {
        String[] lines = content.split("\\R");
        for (int index = 0; index < lines.length; index++) {
            // Markdown 表格由 parseTables 按行列关系解析。这里再次处理会把同一行的
            // 多个车次放进同一段上下文，造成时间和价格串列。
            if (isTableLine(lines[index])) continue;

            Matcher numbers = TRAIN_NUMBER.matcher(lines[index]);
            List<String> trainNumbers = new ArrayList<>();
            while (numbers.find()) trainNumbers.add(numbers.group(1).toUpperCase());
            if (trainNumbers.isEmpty()) continue;

            StringBuilder context = new StringBuilder(lines[index]);
            for (int next = index + 1; next < lines.length && next <= index + 8; next++) {
                if (isTableLine(lines[next])) break;
                if (TRAIN_NUMBER.matcher(lines[next]).find()) break;
                context.append('\n').append(lines[next]);
            }
            for (String trainNumber : trainNumbers) {
                merge(options, parseSegment(direction, trainNumber, context.toString(), origin, destination,
                        seatType, travelers));
            }
        }
    }

    private void parseTables(String content, String direction,
                             String origin, String destination,
                             String seatType, int travelers,
                             Map<String, TransportOption> options) {
        String[] lines = content.split("\\R");
        for (int start = 0; start < lines.length; start++) {
            if (!isTableLine(lines[start])) continue;
            List<List<String>> rows = new ArrayList<>();
            int end = start;
            while (end < lines.length && isTableLine(lines[end])) {
                List<String> cells = cells(lines[end]);
                if (!isSeparatorRow(cells)) rows.add(cells);
                end++;
            }
            start = end - 1;
            if (rows.size() < 2) continue;

            int trainRowIndex = findTransposedTrainRow(rows);
            if (trainRowIndex >= 0) {
                parseTransposedTable(rows, trainRowIndex, direction, origin, destination,
                        seatType, travelers, options);
            } else {
                parseRowOrientedTable(rows, direction, origin, destination,
                        seatType, travelers, options);
            }
        }
    }

    private int findTransposedTrainRow(List<List<String>> rows) {
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            List<String> row = rows.get(rowIndex);
            boolean hasTrainNumberAfterLabel = row.stream().skip(1)
                    .anyMatch(cell -> TRAIN_NUMBER.matcher(cell).find());
            if (hasTrainNumberAfterLabel
                    && (rowIndex == 0 || isTrainLabel(row.getFirst()))) {
                return rowIndex;
            }
        }
        return -1;
    }

    private void parseTransposedTable(List<List<String>> rows, int trainRowIndex,
                                      String direction, String origin, String destination,
                                      String seatType, int travelers,
                                      Map<String, TransportOption> options) {
        List<String> trainRow = rows.get(trainRowIndex);
        for (int column = 1; column < trainRow.size(); column++) {
            Matcher number = TRAIN_NUMBER.matcher(trainRow.get(column));
            if (!number.find()) continue;
            String trainNumber = number.group(1).toUpperCase();
            StringBuilder segment = new StringBuilder("车次：").append(trainNumber);
            for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
                if (rowIndex == trainRowIndex) continue;
                List<String> row = rows.get(rowIndex);
                if (row.size() > column) {
                    segment.append('\n').append(row.getFirst()).append('：').append(row.get(column));
                }
            }
            merge(options, parseSegment(direction, trainNumber, segment.toString(), origin, destination,
                    seatType, travelers));
        }
    }

    private void parseRowOrientedTable(List<List<String>> rows,
                                       String direction, String origin, String destination,
                                       String seatType, int travelers,
                                       Map<String, TransportOption> options) {
        List<String> header = rows.getFirst();
        for (int rowIndex = 1; rowIndex < rows.size(); rowIndex++) {
            List<String> row = rows.get(rowIndex);
            Matcher number = TRAIN_NUMBER.matcher(String.join(" ", row));
            if (!number.find()) continue;

            String trainNumber = number.group(1).toUpperCase();
            StringBuilder segment = new StringBuilder("车次：").append(trainNumber);
            for (int column = 0; column < row.size(); column++) {
                String label = column < header.size() ? header.get(column) : "字段" + column;
                segment.append('\n').append(label).append('：').append(row.get(column));
            }
            merge(options, parseSegment(direction, trainNumber, segment.toString(), origin, destination,
                    seatType, travelers));
        }
    }

    private boolean isTrainLabel(String value) {
        if (value == null) return false;
        String normalized = value.replaceAll("[\\s:*_]+", "");
        return normalized.contains("车次") || normalized.contains("班次");
    }

    private TransportOption parseSegment(String direction, String trainNumber, String segment,
                                         String origin, String destination,
                                         String seatType, int travelers) {
        List<String> times = matches(TIME, segment, 0);
        String departureTime = times.isEmpty() ? null : times.getFirst();
        String arrivalTime = times.size() < 2 ? null : times.get(1);
        String duration = firstGroup(DURATION, segment);

        String departureStation = firstGroup(DEPARTURE_STATION, segment);
        String arrivalStation = firstGroup(ARRIVAL_STATION, segment);
        if (departureStation == null || arrivalStation == null) {
            List<String> stations = matches(STATION, segment, 1).stream()
                    .filter(value -> !List.of("出发站", "始发站", "到达站", "终点站", "终到站", "火车站")
                            .contains(value))
                    .distinct().toList();
            if (departureStation == null && !stations.isEmpty()) departureStation = stations.getFirst();
            if (arrivalStation == null && stations.size() > 1) arrivalStation = stations.get(1);
        }
        if (departureStation == null) departureStation = origin;
        if (arrivalStation == null) arrivalStation = destination;

        String displayedPrice = firstMatch(PRICE, segment);
        BigDecimal unitPrice = exactPrice(displayedPrice);
        BigDecimal totalPrice = unitPrice == null ? null : unitPrice.multiply(BigDecimal.valueOf(travelers));

        String availability = firstGroup(AVAILABILITY, segment);
        if (availability == null) availability = firstMatch(AVAILABILITY_WORD, segment);

        return new TransportOption(direction, trainNumber, departureStation, arrivalStation,
                departureTime, arrivalTime, duration, seatType, availability,
                displayedPrice, unitPrice, travelers, totalPrice, firstMatch(URL, segment));
    }

    private BigDecimal exactPrice(String displayedPrice) {
        if (displayedPrice == null || displayedPrice.matches(".*[Xx].*")) return null;
        String number = displayedPrice.replaceAll("[^\\d.]", "");
        if (number.isBlank()) return null;
        try {
            return new BigDecimal(number);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private void merge(Map<String, TransportOption> options, TransportOption candidate) {
        TransportOption current = options.get(candidate.trainNumber());
        if (current == null || score(candidate) >= score(current)) {
            options.put(candidate.trainNumber(), candidate);
        }
    }

    private int score(TransportOption option) {
        int score = 0;
        if (option.departureTime() != null) score++;
        if (option.arrivalTime() != null) score++;
        if (option.duration() != null) score++;
        if (option.availability() != null) score++;
        if (option.displayedPrice() != null) score++;
        if (option.sourceUrl() != null) score++;
        return score;
    }

    private boolean isTableLine(String line) {
        String trimmed = line.trim();
        return trimmed.startsWith("|") && trimmed.endsWith("|");
    }

    private List<String> cells(String line) {
        String trimmed = line.trim();
        String body = trimmed.substring(1, trimmed.length() - 1);
        return List.of(body.split("\\|", -1)).stream().map(String::trim).toList();
    }

    private boolean isSeparatorRow(List<String> cells) {
        return !cells.isEmpty() && cells.stream().allMatch(cell -> cell.matches(":?-{3,}:?"));
    }

    private String firstGroup(Pattern pattern, String value) {
        Matcher matcher = pattern.matcher(value);
        if (!matcher.find()) return null;
        for (int group = 1; group <= matcher.groupCount(); group++) {
            if (matcher.group(group) != null) return matcher.group(group).trim();
        }
        return matcher.group().trim();
    }

    private String firstMatch(Pattern pattern, String value) {
        Matcher matcher = pattern.matcher(value);
        return matcher.find() ? matcher.group().trim() : null;
    }

    private List<String> matches(Pattern pattern, String value, int group) {
        List<String> result = new ArrayList<>();
        Matcher matcher = pattern.matcher(value);
        while (matcher.find()) result.add(matcher.group(group).trim());
        return result;
    }
}

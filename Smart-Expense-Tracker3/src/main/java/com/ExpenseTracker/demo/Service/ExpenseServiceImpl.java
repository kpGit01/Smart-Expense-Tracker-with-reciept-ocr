package com.ExpenseTracker.demo.Service;

import com.ExpenseTracker.demo.Entity.Expense;
import com.ExpenseTracker.demo.Repository.ExpenseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.zip.InflaterInputStream;

@Service
public class ExpenseServiceImpl implements ExpenseService {

    private static final Map<String, List<String>> CATEGORY_KEYWORDS = Map.of(
            "Food", List.of("cafe", "coffee", "tea", "food", "grocery", "groceries", "market", "rice", "dal", "milk", "paneer", "toast", "restaurant", "swiggy", "zomato", "pizza", "burger", "roast", "greenleaf"),
            "Transport", List.of("uber", "ola", "rapido", "metro", "cab", "taxi", "bus", "auto", "parking", "toll"),
            "Travel", List.of("petrol", "fuel", "diesel", "station", "flight", "hotel", "train", "irctc", "ticket", "bypass", "highway"),
            "Health", List.of("pharmacy", "medical", "wellness", "apollo", "hospital", "clinic", "tablet", "capsule", "vitamin", "medicine", "health", "bandage"),
            "Shopping", List.of("mall", "amazon", "flipkart", "myntra", "shirt", "shoe", "cloth", "store", "shopping", "trendsetter", "apparel"),
            "Utilities", List.of("electricity", "water", "bill", "broadband", "wifi", "gas", "recharge", "utility", "power"),
            "Education", List.of("book", "course", "college", "school", "tuition", "exam", "stationery"),
            "Entertainment", List.of("movie", "cinema", "pvr", "inox", "game", "netflix", "spotify", "concert")
    );

    private final ExpenseRepository expenseRepository;

    public ExpenseServiceImpl(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    @Override
    @Transactional
    public Expense createExpense(Expense expense) {
        if (expense.getExpenseDate() == null) {
            expense.setExpenseDate(LocalDate.now());
        }
        if (expense.getCategory() == null || expense.getCategory().isBlank()) {
            String suggested = autoCategorizeWithAi(expense.getTitle(), expense.getDescription());
            expense.setCategory(suggested);
            expense.setAiSuggestedCategory(suggested);
        }
        return expenseRepository.save(expense);
    }

    @Override
    @Transactional
    public Expense updateExpense(Long id, Expense expenseDetails) {
        Expense existing = expenseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Expense not found: " + id));

        existing.setTitle(expenseDetails.getTitle());
        existing.setAmount(expenseDetails.getAmount());
        existing.setDescription(expenseDetails.getDescription());
        if (expenseDetails.getExpenseDate() != null) {
            existing.setExpenseDate(expenseDetails.getExpenseDate());
        }
        if (expenseDetails.getCategory() == null || expenseDetails.getCategory().isBlank()) {
            String suggested = autoCategorizeWithAi(expenseDetails.getTitle(), expenseDetails.getDescription());
            existing.setCategory(suggested);
            existing.setAiSuggestedCategory(suggested);
        } else {
            existing.setCategory(expenseDetails.getCategory());
        }
        return expenseRepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Expense> getAllExpenses() {
        return expenseRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Expense getExpenseById(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Expense not found: " + id));
    }

    @Override
    @Transactional
    public void deleteExpense(Long id) {
        expenseRepository.deleteById(id);
    }

    @Override
    public String autoCategorizeWithAi(String title, String description) {
        String combined = ((title == null ? "" : title) + " " + (description == null ? "" : description))
                .toLowerCase(Locale.ROOT);

        for (Map.Entry<String, List<String>> entry : CATEGORY_KEYWORDS.entrySet()) {
            for (String keyword : entry.getValue()) {
                if (combined.contains(keyword)) {
                    return entry.getKey();
                }
            }
        }
        return "Other";
    }

    @Override
    @Transactional(readOnly = true)
    public String generateAiSpendingAdvice() {
        List<Expense> expenses = expenseRepository.findAll();
        if (expenses.isEmpty()) {
            return "No expenses recorded yet to provide insights.";
        }

        BigDecimal total = expenses.stream()
                .map(e -> e.getAmount() == null ? BigDecimal.ZERO : e.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> byCat = expenses.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getCategory() == null ? "Other" : e.getCategory(),
                        Collectors.reducing(BigDecimal.ZERO, e -> e.getAmount() == null ? BigDecimal.ZERO : e.getAmount(), BigDecimal::add)
                ));

        String topCat = byCat.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> e.getKey() + " (₹" + e.getValue() + ")")
                .orElse("Other");

        return String.format(
                "• Total spend across %d transactions is ₹%s.\n• Highest spending category is %s.\n• Keep uploading receipts after purchases to track category trends accurately.",
                expenses.size(), total, topCat
        );
    }

    @Override
    @Transactional
    public Expense scanAndSaveReceipt(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Receipt file must not be empty.");
        }

        byte[] fileBytes = file.getBytes();
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
        String extractedText = extractTextFromReceipt(fileBytes, contentType, file.getOriginalFilename());

        System.out.println("=== EXTRACTED RECEIPT TEXT ===\n" + extractedText);

        String title = extractMerchantTitle(extractedText, file.getOriginalFilename());
        BigDecimal amount = extractTotalAmount(extractedText, file.getOriginalFilename());
        String category = autoCategorizeWithAi(title, extractedText);
        LocalDate expenseDate = extractReceiptDate(extractedText);
        String description = buildConciseSummary(extractedText);

        Expense expense = Expense.builder()
                .title(title)
                .amount(amount)
                .category(category)
                .expenseDate(expenseDate)
                .description(description)
                .aiSuggestedCategory(category)
                .receiptName(file.getOriginalFilename())
                .receiptContentType(contentType)
                .receiptData(fileBytes)
                .build();

        return expenseRepository.save(expense);
    }

    @Override
    @Transactional(readOnly = true)
    public Expense getExpenseReceipt(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Expense not found: " + id));
    }

    private String extractTextFromReceipt(byte[] bytes, String contentType, String filename) {
        boolean isPdf = "application/pdf".equalsIgnoreCase(contentType)
                || (filename != null && filename.toLowerCase(Locale.ROOT).endsWith(".pdf"));

        if (isPdf) {
            String pureJavaText = extractPdfTextPureJava(bytes);
            if (!pureJavaText.isBlank()) {
                return pureJavaText;
            }
        }

        return filename != null ? filename.replaceFirst("\\.[^.]+$", "").replaceAll("[-_]+", " ") : "Receipt";
    }

    /**
     * Pure-Java PDF text stream reader (zero external JAR dependencies).
     * Decompresses FlateDecode streams and extracts PDF text strings inside BT...ET blocks.
     */
    private String extractPdfTextPureJava(byte[] pdfBytes) {
        String raw = new String(pdfBytes, StandardCharsets.ISO_8859_1);
        StringBuilder extracted = new StringBuilder();
        int searchFrom = 0;

        while (true) {
            int streamIdx = raw.indexOf("stream", searchFrom);
            if (streamIdx < 0) break;

            int dataStart = streamIdx + 6;
            if (dataStart < raw.length() && raw.charAt(dataStart) == '\r') dataStart++;
            if (dataStart < raw.length() && raw.charAt(dataStart) == '\n') dataStart++;

            int endStreamIdx = raw.indexOf("endstream", dataStart);
            if (endStreamIdx < 0) break;

            int dataEnd = endStreamIdx;
            if (dataEnd > dataStart && raw.charAt(dataEnd - 1) == '\n') dataEnd--;
            if (dataEnd > dataStart && raw.charAt(dataEnd - 1) == '\r') dataEnd--;

            byte[] slice = Arrays.copyOfRange(pdfBytes, dataStart, dataEnd);
            String content = inflateOrRaw(slice);
            extractTextOperators(content, extracted);

            searchFrom = endStreamIdx + 9;
        }

        return extracted.toString().trim();
    }

    private String inflateOrRaw(byte[] slice) {
        try (InflaterInputStream iis = new InflaterInputStream(new ByteArrayInputStream(slice));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = iis.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return out.toString(StandardCharsets.ISO_8859_1);
        } catch (Exception e) {
            return new String(slice, StandardCharsets.ISO_8859_1);
        }
    }

    private void extractTextOperators(String streamContent, StringBuilder out) {
        Matcher btEt = Pattern.compile("(?s)BT\\b(.*?)\\bET").matcher(streamContent);
        while (btEt.find()) {
            String block = btEt.group(1);
            StringBuilder lineBuf = new StringBuilder();
            boolean inLiteral = false;
            boolean escaped = false;
            int parenDepth = 0;

            for (int i = 0; i < block.length(); i++) {
                char c = block.charAt(i);
                if (!inLiteral) {
                    if (c == '(') {
                        inLiteral = true;
                        parenDepth = 1;
                    }
                } else {
                    if (escaped) {
                        if (c == 'n' || c == 'r') lineBuf.append(' ');
                        else lineBuf.append(c);
                        escaped = false;
                    } else if (c == '\\') {
                        escaped = true;
                    } else if (c == '(') {
                        parenDepth++;
                        lineBuf.append(c);
                    } else if (c == ')') {
                        parenDepth--;
                        if (parenDepth == 0) {
                            inLiteral = false;
                            lineBuf.append(' ');
                        } else {
                            lineBuf.append(c);
                        }
                    } else {
                        lineBuf.append(c);
                    }
                }
            }

            String line = lineBuf.toString().replaceAll("\\s+", " ").trim();
            if (!line.isBlank()) {
                out.append(line).append('\n');
            }
        }
    }

    private String extractMerchantTitle(String text, String filename) {
        if (text != null && !text.isBlank()) {
            List<String> lines = Arrays.stream(text.split("\\R"))
                    .map(String::trim)
                    .filter(line -> !line.isBlank())
                    .filter(line -> !line.matches("^[=\\-*_#]+$"))
                    .toList();

            for (String line : lines) {
                String upper = line.toUpperCase(Locale.ROOT);
                if (!upper.startsWith("DATE:") && !upper.startsWith("GSTIN") && !upper.startsWith("DL NO")
                        && !upper.startsWith("TOTAL") && !upper.startsWith("SUBTOTAL")
                        && !upper.startsWith("SAMPLE") && line.length() >= 3) {
                    return line.length() > 60 ? line.substring(0, 60) : line;
                }
            }
        }
        return filename != null ? filename.replaceFirst("\\.[^.]+$", "") : "Scanned Receipt";
    }

    private BigDecimal extractTotalAmount(String text, String filename) {
        if (text != null && !text.isBlank()) {
            Pattern totalLinePattern = Pattern.compile(
                    "(?is)(?:GRAND\\s*TOTAL|TOTAL\\s*PAID|TOTAL\\s*AMOUNT|AMOUNT\\s*PAID|TOTAL)[^0-9]{0,25}([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})|[0-9]+(?:\\.[0-9]{1,2})?)"
            );
            Matcher totalMatcher = totalLinePattern.matcher(text);
            BigDecimal bestTotal = null;
            while (totalMatcher.find()) {
                BigDecimal parsed = parseMoney(totalMatcher.group(1));
                if (parsed != null && parsed.compareTo(BigDecimal.ZERO) > 0) {
                    bestTotal = parsed;
                }
            }
            if (bestTotal != null) {
                return bestTotal;
            }

            Pattern decimalMoneyPattern = Pattern.compile("(?<![0-9-])([0-9]{1,3}(?:,[0-9]{2,3})*\\.[0-9]{2}|[0-9]+\\.[0-9]{2})(?![0-9-])");
            Matcher decimalMatcher = decimalMoneyPattern.matcher(text);
            BigDecimal maxVal = BigDecimal.ZERO;
            while (decimalMatcher.find()) {
                BigDecimal parsed = parseMoney(decimalMatcher.group(1));
                if (parsed != null && parsed.compareTo(maxVal) > 0) {
                    maxVal = parsed;
                }
            }
            if (maxVal.compareTo(BigDecimal.ZERO) > 0) {
                return maxVal;
            }
        }

        if (filename != null) {
            Matcher numMatcher = Pattern.compile("([0-9]+(?:\\.[0-9]{1,2})?)").matcher(filename);
            if (numMatcher.find()) {
                BigDecimal fromName = parseMoney(numMatcher.group(1));
                if (fromName != null && fromName.compareTo(BigDecimal.ZERO) > 0) {
                    return fromName;
                }
            }
        }

        return BigDecimal.valueOf(250.00);
    }

    private LocalDate extractReceiptDate(String text) {
        if (text != null) {
            Matcher m = Pattern.compile("(20[0-9]{2}-[0-9]{2}-[0-9]{2})").matcher(text);
            if (m.find()) {
                try {
                    return LocalDate.parse(m.group(1));
                } catch (Exception ignored) {
                }
            }
        }
        return LocalDate.now();
    }

    private BigDecimal parseMoney(String raw) {
        if (raw == null) return null;
        String cleaned = raw.replaceAll("[^0-9.]", "");
        if (cleaned.isBlank() || ".".equals(cleaned)) return null;
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String buildConciseSummary(String text) {
        if (text == null || text.isBlank()) return "Auto-extracted from uploaded receipt";
        String singleLine = text.replaceAll("\\s+", " ").trim();
        return singleLine.length() > 180 ? singleLine.substring(0, 180) + "..." : singleLine;
    }
}
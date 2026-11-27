package ru.course.lance.service;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import ru.course.lance.model.LanceInput;
import ru.course.lance.model.LavalResult;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDateTime;

public class PdfExportService {

    public void exportToPdf(String filePath, LanceInput input, LavalResult result, BufferedImage diagramImage) {
        Document document = new Document(PageSize.A4);
        try {
            PdfWriter.getInstance(document, new FileOutputStream(filePath));
            document.open();

            // Умный поиск шрифта с поддержкой кириллицы
            BaseFont bf = getCyrillicFont();
            Font titleFont = new Font(bf, 18, Font.BOLD);
            Font headerFont = new Font(bf, 14, Font.BOLD);
            Font normalFont = new Font(bf, 12, Font.NORMAL);

            Paragraph title = new Paragraph("Отчет по расчету кислородной фурмы", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph date = new Paragraph("Дата формирования: " + LocalDateTime.now().toString().replace("T", " "), normalFont);
            date.setAlignment(Element.ALIGN_RIGHT);
            document.add(date);
            document.add(new Paragraph(" "));

            // Таблица 1
            document.add(new Paragraph("1. Исходные данные", headerFont));
            PdfPTable inTable = new PdfPTable(2);
            inTable.setWidthPercentage(100);
            inTable.setWidths(new float[]{60, 40});
            inTable.addCell(new Phrase("Параметр", headerFont));
            inTable.addCell(new Phrase("Значение", headerFont));
            inTable.addCell(new Phrase("Общий расход кислорода", normalFont));
            inTable.addCell(new Phrase(String.format("%.2f нм³/мин", input.qTotalNm3Min()), normalFont));
            inTable.addCell(new Phrase("Давление перед соплом P0", normalFont));
            inTable.addCell(new Phrase(String.format("%.0f Па", input.p0Pa()), normalFont));
            inTable.addCell(new Phrase("Противодавление P1", normalFont));
            inTable.addCell(new Phrase(String.format("%.0f Па", input.p1Pa()), normalFont));
            inTable.addCell(new Phrase("Температура T0", normalFont));
            inTable.addCell(new Phrase(String.format("%.1f К", input.t0K()), normalFont));
            inTable.addCell(new Phrase("Число сопел", normalFont));
            inTable.addCell(new Phrase(String.valueOf(input.nNozzles()), normalFont));
            document.add(inTable);
            document.add(new Paragraph(" "));

            // Таблица 2
            document.add(new Paragraph("2. Результаты расчета", headerFont));
            PdfPTable outTable = new PdfPTable(2);
            outTable.setWidthPercentage(100);
            outTable.setWidths(new float[]{60, 40});
            outTable.addCell(new Phrase("Параметр", headerFont));
            outTable.addCell(new Phrase("Значение", headerFont));
            outTable.addCell(new Phrase("Критическое отношение давлений (βкр)", normalFont));
            outTable.addCell(new Phrase(String.format("%.4f", result.betaKr()), normalFont));
            outTable.addCell(new Phrase("Критический режим истечения", normalFont));
            outTable.addCell(new Phrase(result.criticalMode() ? "ДА" : "НЕТ", normalFont));
            outTable.addCell(new Phrase("Диаметр критического сечения (dкр)", normalFont));
            outTable.addCell(new Phrase(String.format("%.2f мм", result.dKrMm()), normalFont));
            outTable.addCell(new Phrase("Диаметр выходного сечения (dвых)", normalFont));
            outTable.addCell(new Phrase(String.format("%.2f мм", result.dExitMm()), normalFont));
            outTable.addCell(new Phrase("Длина конфузора", normalFont));
            outTable.addCell(new Phrase(String.format("%.2f мм", result.lConvMm()), normalFont));
            outTable.addCell(new Phrase("Длина диффузора", normalFont));
            outTable.addCell(new Phrase(String.format("%.2f мм", result.lDivMm()), normalFont));
            document.add(outTable);

            // Вставка картинки
            if (diagramImage != null) {
                document.add(new Paragraph(" "));
                document.add(new Paragraph("3. Схема сопла Лаваля", headerFont));
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(diagramImage, "png", baos);
                Image pdfImage = Image.getInstance(baos.toByteArray());
                pdfImage.scaleToFit(500, 300);
                pdfImage.setAlignment(Element.ALIGN_CENTER);
                document.add(pdfImage);
            }

            document.close();
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Ошибка при создании PDF: " + e.getMessage(), e);
        }
    }

    // Поиск шрифта Arial в системе
    private BaseFont getCyrillicFont() {
        String[] fontPaths = {
                "/System/Library/Fonts/Supplemental/Arial.ttf", // macOS
                "C:\\Windows\\Fonts\\Arial.ttf",                // Windows
                "/usr/share/fonts/truetype/msttcorefonts/Arial.ttf" // Linux
        };

        for (String path : fontPaths) {
            if (new File(path).exists()) {
                try {
                    return BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                } catch (Exception ignored) {}
            }
        }

        // Если шрифт не найден, используем стандартный (русский может не отобразиться)
        try {
            return BaseFont.createFont(BaseFont.HELVETICA, "Cp1251", BaseFont.NOT_EMBEDDED);
        } catch (Exception e) {
            throw new RuntimeException("Не удалось загрузить шрифт", e);
        }
    }
}
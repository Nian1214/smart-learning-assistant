package com.learning.assistant.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hslf.usermodel.HSLFSlideShow;
import org.apache.poi.hslf.usermodel.HSLFTextShape;
import org.apache.poi.sl.usermodel.Slide;
import org.apache.poi.sl.usermodel.TextShape;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FileReaderService {

    private static final Logger logger = LoggerFactory.getLogger(FileReaderService.class);

    public String readFileContent(MultipartFile file) throws IOException {
        String fileName = file.getOriginalFilename();
        logger.info("开始读取文件: {}", fileName);

        if (fileName == null || fileName.lastIndexOf(".") == -1) {
            throw new IllegalArgumentException("文件名无效");
        }

        String extension = fileName.substring(fileName.lastIndexOf(".")).toLowerCase();

        try (InputStream inputStream = file.getInputStream()) {
            String content;
            switch (extension) {
                case ".txt":
                    content = new String(file.getBytes(), "UTF-8");
                    break;
                case ".pdf":
                    content = readPdf(inputStream);
                    break;
                case ".docx":
                    content = readDocx(inputStream);
                    break;
                case ".pptx":
                    content = readPptx(inputStream);
                    break;
                case ".ppt":
                    content = readPpt(inputStream);
                    break;
                default:
                    throw new IllegalArgumentException("不支持的文件格式: " + extension);
            }
            logger.info("文件读取完成，内容长度: {}", content.length());
            return content;
        }
    }

    private String readPdf(InputStream inputStream) throws IOException {
        try (PDDocument document = PDDocument.load(inputStream)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        }
    }

    private String readDocx(InputStream inputStream) throws IOException {
        try (XWPFDocument document = new XWPFDocument(inputStream);
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

    /**
     * 读取 PPTX (PowerPoint 2007+) 文件内容
     * @param inputStream 文件输入流
     * @return 提取出的文本内容
     * @throws IOException 读取异常
     */
    private String readPptx(InputStream inputStream) throws IOException {
        List<String> slideTexts = new ArrayList<>();
        try (XMLSlideShow slideShow = new XMLSlideShow(inputStream)) {
            List<? extends Slide> slides = slideShow.getSlides();

            for (int i = 0; i < slides.size(); i++) {
                Slide slide = slides.get(i);
                StringBuilder slideText = new StringBuilder();

                // 关键修正：将原始类型List转换为List<Shape>，以帮助编译器进行类型推断
                List<org.apache.poi.sl.usermodel.Shape> shapes = slide.getShapes();

                List<TextShape> textShapes = shapes.stream()
                        .filter(shape -> shape instanceof TextShape)
                        .map(shape -> (TextShape) shape)
                        .collect(Collectors.toList());

                for (TextShape textShape : textShapes) {
                    String text = textShape.getText();
                    if (text != null && !text.trim().isEmpty()) {
                        slideText.append(text).append("\n");
                    }
                }

                if (slideText.length() > 0) {
                    slideTexts.add("=== 幻灯片 " + (i + 1) + " ===\n" + slideText.toString().trim());
                }
            }
        }
        return String.join("\n\n", slideTexts);
    }

    /**
     * 读取 PPT (PowerPoint 97-2003) 文件内容
     * @param inputStream 文件输入流
     * @return 提取出的文本内容
     * @throws IOException 读取异常
     */
    private String readPpt(InputStream inputStream) throws IOException {
        List<String> slideTexts = new ArrayList<>();
        try (HSLFSlideShow slideShow = new HSLFSlideShow(inputStream)) {
            // 修正：使用正确的类名 HSLFSlide
            List<org.apache.poi.hslf.usermodel.HSLFSlide> slides = slideShow.getSlides();

            for (int i = 0; i < slides.size(); i++) {
                // 修正：变量类型同步改为 HSLFSlide
                org.apache.poi.hslf.usermodel.HSLFSlide slide = slides.get(i);
                StringBuilder slideText = new StringBuilder();

                // 修正类型安全
                List<org.apache.poi.hslf.usermodel.HSLFShape> shapes = slide.getShapes();

                List<HSLFTextShape> textShapes = shapes.stream()
                        .filter(shape -> shape instanceof HSLFTextShape)
                        .map(shape -> (HSLFTextShape) shape)
                        .collect(Collectors.toList());

                for (HSLFTextShape textShape : textShapes) {
                    String text = textShape.getText();
                    if (text != null && !text.trim().isEmpty()) {
                        slideText.append(text).append("\n");
                    }
                }

                if (slideText.length() > 0) {
                    slideTexts.add("=== 幻灯片 " + (i + 1) + " ===\n" + slideText.toString().trim());
                }
            }
        }
        return String.join("\n\n", slideTexts);
    }
}
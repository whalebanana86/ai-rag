package org.example.portfolioairag.presentation.api.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.example.portfolioairag.application.port.in.RegisterDocumentUseCase;
import org.example.portfolioairag.presentation.api.response.DocumentResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/documents")
// 실제 운영에서는 텍스트 직접 입력보다 파일 업로드가 더 흔하므로,
// txt/md/pdf를 받아 기존 문서 등록 흐름으로 연결하는 얇은 어댑터 역할만 맡는다.
public class DocumentUploadController {

  private final RegisterDocumentUseCase registerDocumentUseCase;

  public DocumentUploadController(RegisterDocumentUseCase registerDocumentUseCase) {
    this.registerDocumentUseCase = registerDocumentUseCase;
  }

  @PostMapping(
      value = "/upload",
      consumes = MediaType.MULTIPART_FORM_DATA_VALUE
  )
  @ResponseStatus(HttpStatus.CREATED)
  public DocumentResponse upload(
      @RequestParam("file") MultipartFile file,
      @RequestParam(value = "title", required = false) String title,
      @RequestParam(value = "source", required = false) String source
  ) throws IOException {
    if (file.isEmpty()) {
      throw new IllegalArgumentException("uploaded file must not be empty");
    }

    String filename = StringUtils.hasText(file.getOriginalFilename())
        ? file.getOriginalFilename()
        : "uploaded-document";
    String resolvedTitle = StringUtils.hasText(title) ? title : filename;
    String resolvedSource = StringUtils.hasText(source) ? source : "upload/" + filename;
    String extractedContent = extractContent(filename, file);

    return DocumentResponse.from(
        registerDocumentUseCase.register(resolvedTitle, resolvedSource, extractedContent)
    );
  }

  private String extractContent(String filename, MultipartFile file) throws IOException {
    String extension = StringUtils.getFilenameExtension(filename);
    String normalizedExtension = extension == null ? "" : extension.toLowerCase(Locale.ROOT);

    return switch (normalizedExtension) {
      case "txt", "md" -> new String(file.getBytes(), StandardCharsets.UTF_8);
      case "pdf" -> extractPdfText(file.getBytes());
      default -> throw new IllegalArgumentException("unsupported file type: " + normalizedExtension);
    };
  }

  private String extractPdfText(byte[] bytes) throws IOException {
    // PDFBox를 선택한 이유는 순수 JVM 환경에서 바로 동작하고 의존성이 단순해서다.
    try (PDDocument document = Loader.loadPDF(bytes)) {
      return new PDFTextStripper().getText(document);
    }
  }
}

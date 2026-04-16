package org.example.portfolioairag.presentation.api.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.example.portfolioairag.application.port.in.ListDocumentsUseCase;
import org.example.portfolioairag.application.port.in.RegisterDocumentUseCase;
import org.example.portfolioairag.presentation.api.request.RegisterDocumentRequest;
import org.example.portfolioairag.presentation.api.response.DocumentResponse;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/documents")
// 텍스트 직접 등록과 문서 목록 조회를 담당하는 기본 컨트롤러다.
// 업로드 컨트롤러와 분리해서 JSON 등록과 multipart 등록의 책임을 나눴다.
public class DocumentController {

  private final RegisterDocumentUseCase registerDocumentUseCase;
  private final ListDocumentsUseCase listDocumentsUseCase;

  public DocumentController(
      RegisterDocumentUseCase registerDocumentUseCase,
      ListDocumentsUseCase listDocumentsUseCase
  ) {
    this.registerDocumentUseCase = registerDocumentUseCase;
    this.listDocumentsUseCase = listDocumentsUseCase;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public DocumentResponse register(@RequestBody @Valid RegisterDocumentRequest request) {
    return DocumentResponse.from(
        registerDocumentUseCase.register(request.title(), request.source(), request.content())
    );
  }

  @GetMapping
  public List<DocumentResponse> list() {
    return listDocumentsUseCase.list().stream()
        .map(DocumentResponse::from)
        .toList();
  }
}

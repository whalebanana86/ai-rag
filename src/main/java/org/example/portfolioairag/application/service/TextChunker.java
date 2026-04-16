package org.example.portfolioairag.application.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
// 검색 품질을 위해 긴 문서를 작은 의미 단위로 자른다.
// 고정 길이만 쓰지 않고 문단/문장 경계를 우선 찾아 사람이 읽을 만한 청크를 만든다.
public class TextChunker {

  private static final int DEFAULT_CHUNK_SIZE = 800;
  private static final int DEFAULT_CHUNK_OVERLAP = 120;

  public List<String> chunk(String text) {
    String normalized = normalize(text);
    if (normalized.isBlank()) {
      return List.of();
    }

    List<String> chunks = new ArrayList<>();
    int start = 0;

    while (start < normalized.length()) {
      int limit = Math.min(normalized.length(), start + DEFAULT_CHUNK_SIZE);
      int end = findBoundary(normalized, start, limit);
      chunks.add(normalized.substring(start, end).trim());

      if (end >= normalized.length()) {
        break;
      }
      // 약간의 overlap을 두어 경계 부근 정보가 다음 청크에서도 보이게 한다.
      start = Math.max(end - DEFAULT_CHUNK_OVERLAP, start + 1);
    }

    return chunks;
  }

  private String normalize(String text) {
    return text.replace("\r\n", "\n")
        .replace('\r', '\n')
        .replaceAll("\\n{3,}", "\n\n")
        .trim();
  }

  private int findBoundary(String text, int start, int limit) {
    if (limit >= text.length()) {
      return text.length();
    }

    // 문단 -> 문장 -> 공백 순으로 경계를 찾는다.
    // 길이만 맞추는 것보다 검색 스니펫 품질이 더 좋아진다.
    int paragraph = text.lastIndexOf("\n\n", limit);
    if (paragraph > start + 200) {
      return paragraph;
    }

    int sentence = Math.max(
        text.lastIndexOf(". ", limit),
        Math.max(text.lastIndexOf("? ", limit), text.lastIndexOf("! ", limit))
    );
    if (sentence > start + 200) {
      return sentence + 1;
    }

    int whitespace = text.lastIndexOf(' ', limit);
    if (whitespace > start + 200) {
      return whitespace;
    }

    return limit;
  }
}

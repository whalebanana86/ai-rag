package org.example.portfolioairag;

import org.example.portfolioairag.application.service.TextChunker;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextChunkerTests {

  private final TextChunker textChunker = new TextChunker();

  @Test
  void shouldSplitLongTextIntoMultipleChunks() {
    String longText = "A".repeat(900) + "\n\n" + "B".repeat(900);

    var chunks = textChunker.chunk(longText);

    assertThat(chunks).hasSizeGreaterThan(1);
    assertThat(chunks).allSatisfy(chunk -> assertThat(chunk.length()).isLessThanOrEqualTo(800));
  }
}

package org.example.portfolioairag.presentation.api.response;

import java.util.List;

public record SystemOverviewResponse(
    String name,
    List<String> layers,
    List<String> infrastructure,
    List<String> queryFlow
) {
}

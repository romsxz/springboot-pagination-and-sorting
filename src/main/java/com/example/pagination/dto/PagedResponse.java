package com.example.pagination.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Industry-standard paginated response wrapper.
 *
 * Follows RFC 9457 / HAL-like conventions used by major APIs (GitHub, Stripe, Google).
 * Provides all metadata needed for the client to navigate pages without
 * making additional requests.
 *
 * @param <T> the type of content items
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Generic paginated response wrapper following industry standards")
public class PagedResponse<T> {

    @Schema(description = "List of items in the current page")
    private List<T> content;

    @JsonProperty("page")
    @Schema(description = "Pagination metadata")
    private PageMetadata page;

    /**
     * Convenience factory method that creates a PagedResponse from a Spring Data Page.
     */
    public static <T> PagedResponse<T> of(Page<T> springPage) {
        return PagedResponse.<T>builder()
                .content(springPage.getContent())
                .page(PageMetadata.builder()
                        .number(springPage.getNumber())
                        .size(springPage.getSize())
                        .totalElements(springPage.getTotalElements())
                        .totalPages(springPage.getTotalPages())
                        .first(springPage.isFirst())
                        .last(springPage.isLast())
                        .hasNext(springPage.hasNext())
                        .hasPrevious(springPage.hasPrevious())
                        .empty(springPage.isEmpty())
                        .build())
                .build();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "Pagination metadata embedded in every paged response")
    public static class PageMetadata {

        @Schema(description = "Current page number (0-based index)", example = "0")
        private int number;

        @Schema(description = "Number of items per page", example = "10")
        private int size;

        @Schema(description = "Total number of items across all pages", example = "100")
        private long totalElements;

        @Schema(description = "Total number of pages", example = "10")
        private int totalPages;

        @Schema(description = "Whether this is the first page", example = "true")
        private boolean first;

        @Schema(description = "Whether this is the last page", example = "false")
        private boolean last;

        @Schema(description = "Whether a next page exists", example = "true")
        private boolean hasNext;

        @Schema(description = "Whether a previous page exists", example = "false")
        private boolean hasPrevious;

        @Schema(description = "Whether the current page has no content", example = "false")
        private boolean empty;
    }
}

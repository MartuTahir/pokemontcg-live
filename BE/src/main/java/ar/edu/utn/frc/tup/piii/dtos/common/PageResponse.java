package ar.edu.utn.frc.tup.piii.dtos.common;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

/**
 * Paginated response envelope as defined by the API contract:
 * {@code { content, total, page, size }}.
 *
 * <p>{@code page} is exposed <strong>1-indexed</strong> to match the
 * contract example ({@code page=1} is the first page). Spring's internal
 * {@link Page} is 0-indexed; the {@link #fromSpringPage} helper translates.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Paginated response envelope")
public class PageResponse<T> {

    @Schema(description = "Items in the current page")
    private List<T> content;

    @Schema(description = "Total number of elements across all pages", example = "146")
    private long total;

    @Schema(description = "Current page number, 1-indexed (1 is the first page)", example = "1")
    private int page;

    @Schema(description = "Number of items per page", example = "20")
    private int size;

    /**
     * Wraps a Spring {@link Page} into the contract shape, translating the
     * 0-indexed page number to 1-indexed for the API.
     */
    public static <E, T> PageResponse<T> fromSpringPage(Page<E> page, List<T> mappedContent) {
        return PageResponse.<T>builder()
                .content(mappedContent)
                .total(page.getTotalElements())
                .page(page.getNumber() + 1)
                .size(page.getSize())
                .build();
    }
}

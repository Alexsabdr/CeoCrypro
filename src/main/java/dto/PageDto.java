package dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class PageDto<T> {
    private List<T> items;
    private int page;
    private int totalPages;
}

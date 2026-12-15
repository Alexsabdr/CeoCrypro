package model;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class StoredFile {
    private Long id;
    private Long ownerId;
    private String originalName;
    private String storageName;
    private String contentType;
    private long size;
    private LocalDateTime createdAt;
}

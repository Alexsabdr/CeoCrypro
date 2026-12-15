package model;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class User {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String username;
    @ToString.Exclude
    private String passwordHash;
    @ToString.Exclude
    private String recoveryHash;
    private Role role;
    private Long avatarFileId;
    private boolean blocked;
    private LocalDateTime createdAt;
    private LocalDateTime lastLoginAt;
}

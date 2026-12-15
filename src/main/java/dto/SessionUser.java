package dto;

import lombok.*;
import model.Role;
import model.User;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class SessionUser implements Serializable {
    private Long id;
    private String username;
    private Role role;
    private Long avatarFileId;

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public static SessionUser from(User user) {
        return SessionUser.builder()
                .id(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .avatarFileId(user.getAvatarFileId())
                .build();
    }
}

package dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class RegisterForm {
    private String username;
    private String firstName;
    private String lastName;
    private String email;
    @ToString.Exclude
    private String password;
    @ToString.Exclude
    private String passwordRepeat;
}

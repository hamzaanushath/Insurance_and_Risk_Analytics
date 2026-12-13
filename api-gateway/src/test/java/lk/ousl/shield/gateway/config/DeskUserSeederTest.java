package lk.ousl.shield.gateway.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import lk.ousl.shield.gateway.model.DeskUser;
import lk.ousl.shield.gateway.repository.DeskUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class DeskUserSeederTest {

    @Mock
    private DeskUserRepository users;

    @Test
    void seedsTheFiveAccountsWhenTheTableIsEmpty() {
        when(users.count()).thenReturn(0L);
        List<DeskUser> saved = new ArrayList<>();
        when(users.save(any())).thenAnswer(call -> {
            saved.add(call.getArgument(0));
            return call.getArgument(0);
        });
        var encoder = new BCryptPasswordEncoder();

        DeskUserSeeder.seedIfEmpty(users, encoder, "password");

        assertThat(saved).extracting(DeskUser::getUserId)
                .containsExactly("Thasneem", "Ashan", "Fazna", "Anushath", "Zazna");
        assertThat(saved).allSatisfy(user -> {
            assertThat(user.getFullName()).isEqualTo(user.getUserId());
            assertThat(user.getLastAccessedAt()).isNull();
            assertThat(user.getCreatedAt()).isNotNull();
            assertThat(encoder.matches("password", user.getPasswordHash())).isTrue();
        });
    }

    @Test
    void leavesAnExistingTableAlone() {
        when(users.count()).thenReturn(5L);

        DeskUserSeeder.seedIfEmpty(users, new BCryptPasswordEncoder(), "password");

        verify(users, never()).save(any());
    }
}

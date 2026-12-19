package com.pedepro.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pedepro.auth.dto.AuthResponse;
import com.pedepro.auth.dto.LoginRequest;
import com.pedepro.auth.dto.RegisterRequest;
import com.pedepro.common.exception.ConflictException;
import com.pedepro.common.exception.UnauthorizedException;
import com.pedepro.common.security.IssuedToken;
import com.pedepro.common.security.JwtService;
import com.pedepro.restaurant.PlanType;
import com.pedepro.restaurant.Restaurant;
import com.pedepro.restaurant.RestaurantRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registersOwnerAndRestaurantWithDefaultDeliveryFeeAndFreePlan() {
        RegisterRequest request = new RegisterRequest(
                "  Zé Silva  ",
                "  ZE@BurgerDoZe.com.br ",
                "segredo123",
                "  Burger do Zé ",
                "burger-do-ze",
                "5511999991111",
                null);
        Instant expiresAt = Instant.parse("2026-12-20T10:00:00Z");

        when(userRepository.existsByEmailIgnoreCase("ze@burgerdoze.com.br")).thenReturn(false);
        when(restaurantRepository.existsBySlug("burger-do-ze")).thenReturn(false);
        when(passwordEncoder.encode("segredo123")).thenReturn("$2a$10$encoded");
        when(restaurantRepository.save(any(Restaurant.class))).thenAnswer(invocation -> {
            Restaurant saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });
        when(jwtService.generateToken(any(UUID.class), any(UUID.class), eq("ze@burgerdoze.com.br"), eq("OWNER")))
                .thenReturn(new IssuedToken("jwt-token", expiresAt));

        AuthResponse response = authService.register(request);

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresAt()).isEqualTo(expiresAt);
        assertThat(response.owner().name()).isEqualTo("Zé Silva");
        assertThat(response.owner().email()).isEqualTo("ze@burgerdoze.com.br");
        assertThat(response.owner().role()).isEqualTo(UserRole.OWNER);
        assertThat(response.restaurant().name()).isEqualTo("Burger do Zé");
        assertThat(response.restaurant().slug()).isEqualTo("burger-do-ze");
        assertThat(response.restaurant().plan()).isEqualTo(PlanType.FREE);
        assertThat(response.restaurant().deliveryFee()).isEqualByComparingTo("0.00");
        assertThat(response.restaurant().open()).isTrue();
        verify(passwordEncoder).encode("segredo123");
    }

    @Test
    void rejectsDuplicateEmailOnRegister() {
        RegisterRequest request = new RegisterRequest(
                "Zé", "ze@burgerdoze.com.br", "segredo123", "Burger", "burger-do-ze", "5511999991111", null);
        when(userRepository.existsByEmailIgnoreCase("ze@burgerdoze.com.br")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Email");
    }

    @Test
    void rejectsDuplicateSlugOnRegister() {
        RegisterRequest request = new RegisterRequest(
                "Zé", "ze@burgerdoze.com.br", "segredo123", "Burger", "burger-do-ze", "5511999991111", null);
        when(userRepository.existsByEmailIgnoreCase("ze@burgerdoze.com.br")).thenReturn(false);
        when(restaurantRepository.existsBySlug("burger-do-ze")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("slug");
    }

    @Test
    void logsInSuccessfullyWithValidCredentials() {
        Restaurant restaurant = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        ReflectionTestUtils.setField(restaurant, "id", UUID.randomUUID());

        User user = new User(restaurant, "Zé", "ze@burgerdoze.com.br", "$2a$10$encoded", UserRole.OWNER);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());

        Instant expiresAt = Instant.parse("2026-12-20T10:00:00Z");

        when(userRepository.findByEmailIgnoreCaseWithRestaurant("ze@burgerdoze.com.br"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("segredo123", "$2a$10$encoded")).thenReturn(true);
        when(jwtService.generateToken(user.getId(), restaurant.getId(), "ze@burgerdoze.com.br", "OWNER"))
                .thenReturn(new IssuedToken("login-jwt", expiresAt));

        AuthResponse response = authService.login(new LoginRequest("ZE@burgerdoze.com.br", "segredo123"));

        assertThat(response.accessToken()).isEqualTo("login-jwt");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.restaurant().slug()).isEqualTo("burger-do-ze");
    }

    @Test
    void rejectsUnknownEmailOnLoginWithGenericMessage() {
        when(userRepository.findByEmailIgnoreCaseWithRestaurant("naoexiste@teste.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("naoexiste@teste.com", "segredo123")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void rejectsWrongPasswordOnLoginWithGenericMessage() {
        Restaurant restaurant = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        User user = new User(restaurant, "Zé", "ze@burgerdoze.com.br", "$2a$10$encoded", UserRole.OWNER);

        when(userRepository.findByEmailIgnoreCaseWithRestaurant("ze@burgerdoze.com.br"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("errada", "$2a$10$encoded")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("ze@burgerdoze.com.br", "errada")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }
}

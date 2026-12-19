package com.pedepro.auth;

import com.pedepro.auth.dto.AuthResponse;
import com.pedepro.auth.dto.LoginRequest;
import com.pedepro.auth.dto.OwnerMeResponse;
import com.pedepro.auth.dto.OwnerProfileDto;
import com.pedepro.auth.dto.OwnerRestaurantDto;
import com.pedepro.auth.dto.RegisterRequest;
import com.pedepro.common.exception.ConflictException;
import com.pedepro.common.exception.UnauthorizedException;
import com.pedepro.common.security.AuthenticatedOwner;
import com.pedepro.common.security.IssuedToken;
import com.pedepro.common.security.JwtService;
import com.pedepro.restaurant.PlanType;
import com.pedepro.restaurant.Restaurant;
import com.pedepro.restaurant.RestaurantRepository;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String TOKEN_TYPE_BEARER = "Bearer";
    private static final String INVALID_CREDENTIALS_MESSAGE = "Invalid email or password";

    private final RestaurantRepository restaurantRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            RestaurantRepository restaurantRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.restaurantRepository = restaurantRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        String slug = normalize(request.restaurantSlug());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email is already registered");
        }
        if (restaurantRepository.existsBySlug(slug)) {
            throw new ConflictException("Restaurant slug is already taken");
        }

        BigDecimal deliveryFee = request.deliveryFee() != null ? request.deliveryFee() : BigDecimal.ZERO;

        Restaurant restaurant = restaurantRepository.save(new Restaurant(
                request.restaurantName().trim(),
                slug,
                PlanType.FREE,
                request.whatsapp().trim(),
                deliveryFee,
                true));

        User user = userRepository.save(new User(
                restaurant,
                request.ownerName().trim(),
                email,
                passwordEncoder.encode(request.password()),
                UserRole.OWNER));

        return issueAuthResponse(user, restaurant);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = normalize(request.email());

        User user = userRepository
                .findByEmailIgnoreCaseWithRestaurant(email)
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE);
        }

        return issueAuthResponse(user, user.getRestaurant());
    }

    @Transactional(readOnly = true)
    public OwnerMeResponse getCurrentOwner(AuthenticatedOwner principal) {
        User user = userRepository
                .findByIdAndRestaurantIdWithRestaurant(principal.userId(), principal.restaurantId())
                .orElseThrow(() -> new UnauthorizedException("Authenticated owner no longer exists"));

        return new OwnerMeResponse(toOwnerDto(user), toRestaurantDto(user.getRestaurant()));
    }

    private AuthResponse issueAuthResponse(User user, Restaurant restaurant) {
        IssuedToken issued = jwtService.generateToken(
                user.getId(),
                restaurant.getId(),
                user.getEmail(),
                user.getRole().name());
        return new AuthResponse(
                issued.token(), TOKEN_TYPE_BEARER, issued.expiresAt(), toOwnerDto(user), toRestaurantDto(restaurant));
    }

    private OwnerProfileDto toOwnerDto(User user) {
        return new OwnerProfileDto(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }

    private OwnerRestaurantDto toRestaurantDto(Restaurant restaurant) {
        return new OwnerRestaurantDto(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getSlug(),
                restaurant.getPlan(),
                restaurant.getWhatsapp(),
                restaurant.getDeliveryFee(),
                restaurant.isOpen());
    }

    private String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
